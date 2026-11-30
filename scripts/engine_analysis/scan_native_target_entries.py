#!/usr/bin/env python3
"""Emit exact PE runtime-function entries for a focused list of native target RVAs."""
from __future__ import annotations
import argparse, json, mmap, struct
from pathlib import Path

def parse_pe(mm):
    if mm[:2] != b"MZ":
        raise ValueError("not an MZ executable")
    peoff=struct.unpack_from("<I",mm,0x3c)[0]
    if mm[peoff:peoff+4] != b"PE\0\0":
        raise ValueError("PE signature missing")
    coff=peoff+4
    _,nsects,_,_,_,opt_size,_=struct.unpack_from("<HHIIIHH",mm,coff)
    opt=coff+20
    if struct.unpack_from("<H",mm,opt)[0] != 0x20b:
        raise ValueError("expected PE32+")
    image_base=struct.unpack_from("<Q",mm,opt+24)[0]
    image_size=struct.unpack_from("<I",mm,opt+56)[0]
    dirs=opt+112
    ex_rva,ex_size=struct.unpack_from("<II",mm,dirs+3*8)
    sections=[]
    sh=opt+opt_size
    for i in range(nsects):
        off=sh+i*40
        vs,va,rs,rp=struct.unpack_from("<IIII",mm,off+8)
        flags=struct.unpack_from("<I",mm,off+36)[0]
        sections.append((va,vs,rs,rp,bool(flags&0x20000000)))
    return image_base,image_size,ex_rva,ex_size,sections

def rva_to_raw(rva,sections):
    for va,vs,rs,rp,executable in sections:
        if va <= rva < va+rs:
            return rp+rva-va
    return None

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--targets-json",type=Path,required=True,
                    help="native-target-call-summary.json from scan_native_target_callers.py")
    ap.add_argument("--out",type=Path,required=True)
    args=ap.parse_args()
    targets=json.loads(args.targets_json.read_text(encoding="utf-8"))["targets"]
    args.out.mkdir(parents=True,exist_ok=True)
    with args.binary.open("rb") as f:
        mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
        try:
            image_base,image_size,ex_rva,ex_size,sections=parse_pe(mm)
            ex_off=rva_to_raw(ex_rva,sections)
            if not ex_rva or not ex_size or ex_off is None:
                raise SystemExit("PE exception directory unavailable")
            runtime=[]
            for off in range(ex_off,min(ex_off+ex_size,len(mm))-11,12):
                begin,end,unwind=struct.unpack_from("<III",mm,off)
                if begin<end<=image_size:
                    if any(ex and va<=begin<va+max(vs,rs) for va,vs,rs,rp,ex in sections):
                        runtime.append((begin,end,unwind))
            runtime.sort()
            rows=[]
            for raw,label in targets.items():
                target=int(raw,16)
                found=next((x for x in runtime if x[0] <= target < x[1]),None)
                if found is None:
                    rows.append({"target_rva":raw,"target_name":label,"status":"NO_RUNTIME_FUNCTION"})
                    continue
                begin,end,unwind=found
                rows.append({
                    "target_rva":raw,"target_name":label,"status":"RESOLVED",
                    "function_start_rva":f"0x{begin:X}",
                    "function_end_rva":f"0x{end:X}",
                    "unwind_info_rva":f"0x{unwind:X}"
                })
            with (args.out/"native-target-entry-xrefs.tsv").open("w",encoding="utf-8") as out:
                out.write("from_rva\tto_rva\treference_kind\ttarget_name\tinstruction_pattern\tcaller_function_rva\tcaller_function_end_rva\tunwind_info_rva\n")
                for x in rows:
                    if x["status"]!="RESOLVED": continue
                    start=x["function_start_rva"]
                    out.write("\t".join((start,x["target_rva"],"TARGET_ENTRY",x["target_name"],
                        "FUNCTION_ENTRY",start,x["function_end_rva"],x["unwind_info_rva"]))+"\n")
            summary={"binary":str(args.binary),"runtime_function_count":len(runtime),
                     "requested_target_count":len(targets),
                     "resolved_target_count":sum(x["status"]=="RESOLVED" for x in rows),
                     "unresolved_targets":[x for x in rows if x["status"]!="RESOLVED"],
                     "resolved_targets":[x for x in rows if x["status"]=="RESOLVED"]}
            (args.out/"native-target-entry-summary.json").write_text(json.dumps(summary,indent=2),encoding="utf-8")
            print(json.dumps(summary,indent=2))
            if summary["resolved_target_count"]==0:
                raise SystemExit("no target RVAs resolve to PE runtime functions")
        finally:
            mm.close()

if __name__=="__main__":
    main()
