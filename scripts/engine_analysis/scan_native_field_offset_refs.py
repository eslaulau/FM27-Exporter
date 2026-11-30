#!/usr/bin/env python3
"""Locate native x64 memory operands that reference selected structure offsets.

Uses a cheap raw-byte prefilter, PE exception-directory function boundaries, and
Capstone operand decoding to confirm each memory reference. Intended for focused
field-consumer tracing (e.g. MATCH_PLAYER + 0x6D90 action flags).
"""
from __future__ import annotations

import argparse
import bisect
import json
import mmap
import struct
from collections import defaultdict
from pathlib import Path

def parse_pe(mm):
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
    dirs = opt + 112
    ex_rva, ex_size = struct.unpack_from("<II", mm, dirs + 3 * 8)
    sections = []
    sh = opt + opt_size
    for i in range(nsects):
        off = sh + i * 40
        name = mm[off:off + 8].split(b"\0", 1)[0].decode("ascii", "replace")
        vs, va, rs, rp = struct.unpack_from("<IIII", mm, off + 8)
        flags = struct.unpack_from("<I", mm, off + 36)[0]
        sections.append({
            "name": name, "virtual_size": vs, "va": va,
            "raw_size": rs, "raw_ptr": rp,
            "executable": bool(flags & 0x20000000),
        })
    return image_base, image_size, headers_size, ex_rva, ex_size, sections

def rva_to_raw(rva, headers_size, sections):
    if rva < headers_size:
        return rva
    for s in sections:
        if s["va"] <= rva < s["va"] + s["raw_size"]:
            return s["raw_ptr"] + rva - s["va"]
    return None

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--binary", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--offset", action="append", default=None,
                    help="structure displacement to find (repeatable; defaults to 0x6D90 only when omitted)")
    ap.add_argument("--max-function-size", type=lambda x: int(x, 0), default=0x30000)
    ap.add_argument("--exclude-base", action="append", default=[],
                    help="exclude memory operands using this base register (repeatable; e.g. rbp/rsp)")
    args = ap.parse_args()
    offsets = sorted(set(int(x, 0) for x in (args.offset or ["0x6D90"])))

    try:
        from capstone import Cs, CS_ARCH_X86, CS_MODE_64, CS_AC_READ, CS_AC_WRITE
        from capstone.x86 import X86_OP_MEM
    except ImportError as exc:
        raise SystemExit("capstone is required: pip install capstone==5.0.6") from exc

    args.out.mkdir(parents=True, exist_ok=True)
    with args.binary.open("rb") as f:
        mm = mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ)
        try:
            image_base, image_size, headers_size, ex_rva, ex_size, sections = parse_pe(mm)
            ex_off = rva_to_raw(ex_rva, headers_size, sections)
            if not ex_rva or not ex_size or ex_off is None:
                raise SystemExit("PE Exception Directory unavailable")
            runtime = []
            for off in range(ex_off, min(ex_off + ex_size, len(mm)) - 11, 12):
                begin, end, unwind = struct.unpack_from("<III", mm, off)
                if begin < end <= image_size and unwind < image_size:
                    if any(s["executable"] and s["va"] <= begin <
                           s["va"] + max(s["virtual_size"], s["raw_size"]) for s in sections):
                        runtime.append((begin, end, unwind))
            runtime.sort()
            starts = [x[0] for x in runtime]
            by_start = {a: (b, u) for a, b, u in runtime}

            candidate_sites = defaultdict(set)
            for offset in offsets:
                if offset < 0 or offset > 0x7FFFFFFF:
                    raise SystemExit(f"offset out of supported disp32 range: {offset:#x}")
                needle = struct.pack("<I", offset)
                for sec in sections:
                    if not sec["executable"] or sec["raw_size"] < 4:
                        continue
                    lo = sec["raw_ptr"]
                    hi = min(lo + sec["raw_size"], len(mm))
                    pos = mm.find(needle, lo, hi)
                    while pos != -1:
                        site_rva = sec["va"] + pos - lo
                        idx = bisect.bisect_right(starts, site_rva) - 1
                        if idx >= 0:
                            begin, end, _ = runtime[idx]
                            if begin <= site_rva < end and end - begin <= args.max_function_size:
                                candidate_sites[begin].add(offset)
                        pos = mm.find(needle, pos + 1, hi)

            md = Cs(CS_ARCH_X86, CS_MODE_64)
            md.detail = True
            confirmed = []
            decoded_functions = 0
            for begin, wanted_offsets in sorted(candidate_sites.items()):
                end, unwind = by_start[begin]
                raw = rva_to_raw(begin, headers_size, sections)
                size = end - begin
                if raw is None or raw + size > len(mm):
                    continue
                decoded_functions += 1
                code = mm[raw:raw + size]
                for ins in md.disasm(code, image_base + begin):
                    for op_index, op in enumerate(ins.operands):
                        if op.type != X86_OP_MEM or op.mem.disp not in wanted_offsets:
                            continue
                        base_name = ins.reg_name(op.mem.base) if op.mem.base else ""
                        if base_name in {x.lower() for x in args.exclude_base}:
                            continue
                        access = op.access
                        access_name = ("READ" if access & CS_AC_READ else "") + (
                            "+WRITE" if access & CS_AC_WRITE else "")
                        if not access_name:
                            access_name = "UNKNOWN"
                        confirmed.append({
                            "function_rva": f"0x{begin:X}",
                            "function_end_rva": f"0x{end:X}",
                            "instruction_rva": f"0x{ins.address - image_base:X}",
                            "offset": f"0x{op.mem.disp:X}",
                            "access": access_name,
                            "mnemonic": ins.mnemonic,
                            "operands": ins.op_str,
                            "memory_base": base_name,
                            "memory_index": ins.reg_name(op.mem.index) if op.mem.index else "",
                            "memory_scale": op.mem.scale,
                            "operand_index": op_index,
                            "bytes": ins.bytes.hex(),
                            "unwind_rva": f"0x{unwind:X}",
                        })

            confirmed.sort(key=lambda x: (int(x["offset"], 16),
                                          int(x["function_rva"], 16),
                                          int(x["instruction_rva"], 16)))
            (args.out / "native-field-offset-xrefs.json").write_text(
                json.dumps({
                    "offsets": [f"0x{x:X}" for x in offsets],
                    "runtime_function_count": len(runtime),
                    "candidate_function_count": len(candidate_sites),
                    "candidate_functions_decoded": decoded_functions,
                    "confirmed_memory_operands": len(confirmed),
                    "excluded_base_registers": sorted(set(x.lower() for x in args.exclude_base)),
                    "references": confirmed,
                }, indent=2), encoding="utf-8")
            with (args.out / "native-field-offset-xrefs.tsv").open("w", encoding="utf-8") as out:
                cols = ("offset", "access", "function_rva", "function_end_rva",
                        "instruction_rva", "mnemonic", "operands", "memory_base",
                        "memory_index", "memory_scale", "operand_index", "bytes", "unwind_rva")
                out.write("\t".join(cols) + "\n")
                for row in confirmed:
                    out.write("\t".join(str(row[c]) for c in cols) + "\n")
            summary = {
                "offsets": [f"0x{x:X}" for x in offsets],
                "runtime_function_count": len(runtime),
                "candidate_function_count": len(candidate_sites),
                "candidate_functions_decoded": decoded_functions,
                "confirmed_memory_operands": len(confirmed),
                "excluded_base_registers": sorted(set(x.lower() for x in args.exclude_base)),
                "references_by_offset": {
                    f"0x{x:X}": sum(1 for row in confirmed if int(row["offset"], 16) == x)
                    for x in offsets
                },
            }
            (args.out / "native-field-offset-summary.json").write_text(
                json.dumps(summary, indent=2), encoding="utf-8")
            print(json.dumps(summary, indent=2))
            if not confirmed:
                raise SystemExit("no confirmed memory operands for requested offsets")
        finally:
            mm.close()

if __name__ == "__main__":
    main()
