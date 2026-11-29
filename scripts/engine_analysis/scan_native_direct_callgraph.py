#!/usr/bin/env python3
"""Build a precise x64 direct-call graph for selected FM27 native functions.

Uses PE exception-directory runtime-function boundaries and Capstone instruction
decoding. Only decoded CALL instructions with immediate relative targets are
reported; indirect calls are intentionally listed as unresolved by omission.
"""
from __future__ import annotations
import argparse, bisect, csv, mmap, struct
from pathlib import Path

def parse_pe(mm):
    if mm[:2] != b"MZ": raise ValueError("not an MZ executable")
    peoff=struct.unpack_from("<I",mm,0x3C)[0]
    if mm[peoff:peoff+4] != b"PE\0\0": raise ValueError("PE signature missing")
    coff=peoff+4
    _,nsects,_,_,_,opt_size,_=struct.unpack_from("<HHIIIHH",mm,coff)
    opt=coff+20
    if struct.unpack_from("<H",mm,opt)[0] != 0x20B: raise ValueError("expected PE32+")
    image_base=struct.unpack_from("<Q",mm,opt+24)[0]
    image_size=struct.unpack_from("<I",mm,opt+56)[0]
    headers_size=struct.unpack_from("<I",mm,opt+60)[0]
    ex_rva,ex_size=struct.unpack_from("<II",mm,opt+112+3*8)
    sections=[]
    sh=opt+opt_size
    for i in range(nsects):
        off=sh+i*40
        name=mm[off:off+8].split(b"\0",1)[0].decode("ascii","replace")
        vs,va,rs,rp=struct.unpack_from("<IIII",mm,off+8)
        flags=struct.unpack_from("<I",mm,off+36)[0]
        sections.append(dict(name=name,virtual_size=vs,va=va,raw_size=rs,raw_ptr=rp,executable=bool(flags&0x20000000)))
    return image_base,image_size,headers_size,ex_rva,ex_size,sections

def rva_to_raw(rva,headers_size,sections):
    if rva < headers_size: return rva
    for s in sections:
        if s["va"] <= rva < s["va"]+s["raw_size"]:
            return s["raw_ptr"]+rva-s["va"]
    return None

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--target",action="append",required=True,help="target VA, repeatable")
    ap.add_argument("--seed-target",action="append",default=["0x1848EFBC0"],help="target whose direct callers should be decompiled")
    ap.add_argument("--max-caller-seeds",type=int,default=32)
    a=ap.parse_args()
    try:
        from capstone import Cs,CS_ARCH_X86,CS_MODE_64
        from capstone.x86 import X86_OP_IMM
    except ImportError as e: raise SystemExit("pip install capstone==5.0.6") from e
    targets={int(x,0) for x in a.target}
    a.out.mkdir(parents=True,exist_ok=True)
    with a.binary.open("rb") as f:
      mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
      try:
        image_base,image_size,headers_size,ex_rva,ex_size,sections=parse_pe(mm)
        ex_off=rva_to_raw(ex_rva,headers_size,sections)
        if ex_off is None: raise SystemExit("PE exception directory unavailable")
        runtime=[]
        for off in range(ex_off,min(ex_off+ex_size,len(mm))-11,12):
            begin,end,unwind=struct.unpack_from("<III",mm,off)
            if begin<end<=image_size and unwind<image_size and any(
              s["executable"] and s["va"]<=begin<s["va"]+max(s["virtual_size"],s["raw_size"]) for s in sections):
                runtime.append((begin,end,unwind))
        runtime.sort()
        starts=[x[0] for x in runtime]
        by_start={b:(e,u) for b,e,u in runtime}
        md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True
        rows=[]
        seed_rvas={t-image_base for t in targets}
        # Outgoing direct calls for each target function.
        for target in sorted(targets):
            rva=target-image_base
            if rva not in by_start: continue
            end,_=by_start[rva]; raw=rva_to_raw(rva,headers_size,sections)
            if raw is None: continue
            for ins in md.disasm(mm[raw:raw+end-rva],target):
                if ins.mnemonic=="call" and ins.operands and ins.operands[0].type==X86_OP_IMM:
                    rows.append(("OUT_CALL",target,ins.address,ins.operands[0].imm))
        # Scan each runtime function for direct callers to target set.
        decoded=0
        for begin,end,_ in runtime:
            raw=rva_to_raw(begin,headers_size,sections)
            if raw is None or raw+end-begin>len(mm): continue
            code=mm[raw:raw+end-begin]
            if b"\xe8" not in code: continue
            decoded+=1
            for ins in md.disasm(code,image_base+begin):
                if ins.mnemonic=="call" and ins.operands and ins.operands[0].type==X86_OP_IMM:
                    dest=ins.operands[0].imm
                    if dest in targets:
                        rows.append(("IN_CALL",dest,ins.address,image_base+begin))
        rows.sort(key=lambda x:(x[0],x[1],x[2],x[3]))
        out=a.out/"native-direct-callgraph.tsv"
        with out.open("w",newline="",encoding="utf-8") as fp:
            w=csv.writer(fp,delimiter="\t")
            w.writerow(["direction","target_va","callsite_va","caller_or_callee_va"])
            w.writerows([[d,f"0x{t:X}",f"0x{s:X}",f"0x{o:X}"] for d,t,s,o in rows])
        callers={}
        for d,t,s,o in rows:
            if d=="IN_CALL": callers.setdefault(t,set()).add(o)
        seed=[]
        seed_targets=[int(x,0) for x in a.seed_target]
        for primary in seed_targets:
            for va in sorted(callers.get(primary,set()))[:a.max_caller_seeds]:
                if va not in seed: seed.append(va)
        (a.out/"movement-output-caller-seeds.txt").write_text("".join(f"0x{x:X}\n" for x in seed),encoding="utf-8")
        print(f"runtime_functions={len(runtime)} decoded_with_e8={decoded} direct_call_edges={len(rows)}")
        for t in sorted(targets):
            print(f"target=0x{t:X} callers={len(callers.get(t,set()))}")
        print("caller_seeds="+",".join(f"0x{x:X}" for x in seed))
      finally: mm.close()

if __name__=="__main__": main()
