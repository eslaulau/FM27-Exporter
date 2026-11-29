#!/usr/bin/env python3
"""Dump verified FM27 native XG scaling constants from the PE image.

All addresses are RVAs relative to the PE ImageBase. This is a read-only
inspection utility; it does not execute or modify the game binary.
"""
from __future__ import annotations

import argparse
import json
import struct
from pathlib import Path

TARGETS = {
    "xg_coefficient_integer_divisor_fVar11": 0x4EE9D98,
    "xg_typed_value_float_lower_bound_fVar10": 0x4E8C3FC,
    "xg_typed_value_double_lower_bound_dVar9": 0x4D04D70,
    "xg_typed_value_double_upper_bound_dVar9b": 0x4D04D50,
    "xg_evaluator_exp_denominator": 0x4C58A74,
    "xg_evaluator_input_scale_xor_key": 0x4C5AD40,
}


def parse_pe(path: Path) -> tuple[int, list[dict]]:
    with path.open("rb") as f:
        dos = f.read(0x40)
        if dos[:2] != b"MZ":
            raise ValueError("missing MZ signature")
        pe_off = struct.unpack_from("<I", dos, 0x3C)[0]
        f.seek(pe_off)
        if f.read(4) != b"PE\0\0":
            raise ValueError("missing PE signature")
        coff = f.read(20)
        machine, nsec, _, _, _, opt_size, _ = struct.unpack("<HHIIIHH", coff)
        opt = f.read(opt_size)
        magic = struct.unpack_from("<H", opt, 0)[0]
        if magic != 0x20B:
            raise ValueError(f"expected PE32+, optional magic={magic:#x}")
        image_base = struct.unpack_from("<Q", opt, 24)[0]
        section_off = pe_off + 4 + 20 + opt_size
        f.seek(section_off)
        sections = []
        for _ in range(nsec):
            h = f.read(40)
            name = h[:8].split(b"\0", 1)[0].decode("ascii", errors="replace")
            virtual_size, virtual_address, raw_size, raw_ptr = struct.unpack_from("<IIII", h, 8)
            sections.append({
                "name": name, "virtual_size": virtual_size,
                "virtual_address": virtual_address, "raw_size": raw_size,
                "raw_ptr": raw_ptr,
            })
    if machine != 0x8664:
        raise ValueError(f"expected AMD64 image, machine={machine:#x}")
    return image_base, sections


def rva_to_offset(rva: int, sections: list[dict]) -> tuple[int, dict]:
    for s in sections:
        span = max(s["virtual_size"], s["raw_size"])
        if s["virtual_address"] <= rva < s["virtual_address"] + span:
            delta = rva - s["virtual_address"]
            if delta >= s["raw_size"]:
                raise ValueError(f"RVA {rva:#x} lies in zero-fill area of {s['name']}")
            return s["raw_ptr"] + delta, s
    raise ValueError(f"RVA {rva:#x} is not mapped by any PE section")


def dump(path: Path) -> dict:
    image_base, sections = parse_pe(path)
    result = {
        "binary": str(path),
        "image_base": hex(image_base),
        "sections": sections,
        "targets": {},
    }
    with path.open("rb") as f:
        for name, rva in TARGETS.items():
            offset, section = rva_to_offset(rva, sections)
            f.seek(offset)
            raw = f.read(32)
            if len(raw) < 8:
                raise ValueError(f"short read for {name}")
            entry = {
                "rva": hex(rva), "va": hex(image_base + rva),
                "file_offset": hex(offset), "section": section["name"],
                "bytes_hex": raw.hex(),
                "u32_words": [hex(x) for x in struct.unpack_from("<8I", raw)],
                "f32_values": list(struct.unpack_from("<8f", raw)),
                "f64_values": list(struct.unpack_from("<4d", raw)),
            }
            result["targets"][name] = entry
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("binary", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    result = dump(args.binary)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({
        "image_base": result["image_base"],
        "targets": {
            k: {
                "rva": v["rva"], "section": v["section"],
                "bytes_hex": v["bytes_hex"][:16],
                "f32_first": v["f32_values"][0],
                "u32_first": v["u32_words"][0],
            } for k, v in result["targets"].items()
        },
    }, indent=2))


if __name__ == "__main__":
    main()
