#!/usr/bin/env python3
"""Resolve requested FM27 VAs to exact x64 PE runtime-function ranges.

The Windows x64 Exception Directory (.pdata) contains RUNTIME_FUNCTION entries
(BeginAddress, EndAddress, UnwindInfoAddress). This emits exact [begin, end)
ranges for Ghidra function-body construction, avoiding one-instruction bodies
created by createFunction(entry, null) under -noanalysis.
"""
from __future__ import annotations

import argparse
import bisect
import json
import mmap
import struct
from pathlib import Path


def parse_pe(mm: mmap.mmap):
    if mm[:2] != b"MZ":
        raise ValueError("not an MZ executable")
    peoff = struct.unpack_from("<I", mm, 0x3C)[0]
    if mm[peoff:peoff + 4] != b"PE\0\0":
        raise ValueError("PE signature missing")
    coff = peoff + 4
    _, nsects, _, _, _, opt_size, _ = struct.unpack_from("<HHIIIHH", mm, coff)
    opt = coff + 20
    if struct.unpack_from("<H", mm, opt)[0] != 0x20B:
        raise ValueError("expected PE32+")
    image_base = struct.unpack_from("<Q", mm, opt + 24)[0]
    image_size = struct.unpack_from("<I", mm, opt + 56)[0]
    headers_size = struct.unpack_from("<I", mm, opt + 60)[0]
    ex_rva, ex_size = struct.unpack_from("<II", mm, opt + 112 + 3 * 8)
    sections = []
    sh = opt + opt_size
    for i in range(nsects):
        off = sh + i * 40
        vs, va, rs, rp = struct.unpack_from("<IIII", mm, off + 8)
        flags = struct.unpack_from("<I", mm, off + 36)[0]
        sections.append({
            "va": va, "virtual_size": vs, "raw_size": rs, "raw_ptr": rp,
            "executable": bool(flags & 0x20000000),
        })
    return image_base, image_size, headers_size, ex_rva, ex_size, sections


def rva_to_raw(rva: int, headers_size: int, sections: list[dict]) -> int | None:
    if rva < headers_size:
        return rva
    for sec in sections:
        if sec["va"] <= rva < sec["va"] + sec["raw_size"]:
            return sec["raw_ptr"] + rva - sec["va"]
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--binary", type=Path, required=True)
    ap.add_argument("--seeds", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    args = ap.parse_args()

    requested = []
    for line in args.seeds.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and line.lower().startswith("0x"):
            requested.append(int(line, 16))
    requested = sorted(set(requested))

    with args.binary.open("rb") as fp:
        mm = mmap.mmap(fp.fileno(), 0, access=mmap.ACCESS_READ)
        try:
            image_base, image_size, headers_size, ex_rva, ex_size, sections = parse_pe(mm)
            ex_off = rva_to_raw(ex_rva, headers_size, sections)
            if not ex_rva or not ex_size or ex_off is None:
                raise SystemExit("PE x64 Exception Directory unavailable")

            runtime = []
            for off in range(ex_off, min(ex_off + ex_size, len(mm)) - 11, 12):
                begin, end, unwind = struct.unpack_from("<III", mm, off)
                if not (begin < end <= image_size and unwind < image_size):
                    continue
                if not any(
                    sec["executable"] and sec["va"] <= begin <
                    sec["va"] + max(sec["virtual_size"], sec["raw_size"])
                    for sec in sections
                ):
                    continue
                runtime.append((begin, end))
            runtime.sort()
            starts = [item[0] for item in runtime]
            exact = {begin: end for begin, end in runtime}

            resolved = {}
            unresolved = []
            for va in requested:
                rva = va - image_base
                end = exact.get(rva)
                if end is None:
                    idx = bisect.bisect_right(starts, rva) - 1
                    if idx >= 0:
                        begin, candidate_end = runtime[idx]
                        if begin <= rva < candidate_end:
                            unresolved.append({
                                "requested_va": f"0x{va:X}",
                                "reason": "seed is inside a runtime function, not at its entry",
                                "containing_entry": f"0x{image_base + begin:X}",
                            })
                            continue
                    unresolved.append({
                        "requested_va": f"0x{va:X}",
                        "reason": "no exact runtime-function entry",
                    })
                    continue
                resolved[rva] = end

            args.out.parent.mkdir(parents=True, exist_ok=True)
            with args.out.open("w", encoding="utf-8", newline="") as out:
                out.write("entry_va\tend_va_exclusive\tsize_bytes\n")
                for begin, end in sorted(resolved.items()):
                    out.write(
                        f"0x{image_base + begin:X}\t0x{image_base + end:X}\t{end - begin}\n"
                    )
            report = {
                "image_base": f"0x{image_base:X}",
                "runtime_function_count": len(runtime),
                "requested_seed_count": len(requested),
                "resolved_exact_entry_count": len(resolved),
                "unresolved": unresolved,
                "ranges_tsv": str(args.out),
            }
            args.out.with_suffix(".summary.json").write_text(
                json.dumps(report, indent=2), encoding="utf-8"
            )
            print(json.dumps(report, indent=2))
            if unresolved:
                print("WARNING: some requested VAs did not resolve to exact .pdata entries")
        finally:
            mm.close()


if __name__ == "__main__":
    main()
