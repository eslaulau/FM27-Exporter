#!/usr/bin/env python3
"""Focused RIP-relative global and structure-field xrefs for the FM27 XG model registry."""
from __future__ import annotations
import argparse, bisect, json, mmap, struct
from collections import defaultdict
from pathlib import Path

def parse_pe(mm):
    if mm[:2] != b"MZ": raise ValueError("not an MZ executable")
    peoff=struct.unpack_from("<I",mm,0x3c)[0]
    if mm[peoff:peoff+4] != b"PE\0\0": raise ValueError("PE signature missing")
    coff=peoff+4
    machine,nsects,_,_,_,opt_size,_=struct.unpack_from("<HHIIIHH",mm,coff)
    opt=coff+20
    if struct.unpack_from("<H",mm,opt)[0] != 0x20b: raise ValueError("expected PE32+")
    image_base=struct.unpack_from("<Q",mm,opt+24)[0]
    image_size=struct.unpack_from("<I",mm,opt+56)[0]
    headers_size=struct.unpack_from("<I",mm,opt+60)[0]
    dirs=opt+112
    ex_rva,ex_size=struct.unpack_from("<II",mm,dirs+3*8)
    sections=[]
    sh=opt+opt_size
    for i in range(nsects):
        off=sh+i*40
        name=mm[off:off+8].split(b"\0",1)[0].decode("ascii","replace")
        vs,va,rs,rp=struct.unpack_from("<IIII",mm,off+8)
        flags=struct.unpack_from("<I",mm,off+36)[0]
        sections.append({"name":name,"va":va,"virtual_size":vs,"raw_size":rs,"raw_ptr":rp,
                         "executable":bool(flags&0x20000000)})
    return image_base,image_size,headers_size,ex_rva,ex_size,sections

def rva_to_raw(rva,headers_size,sections):
    if rva<headers_size: return rva
    for sec in sections:
        if sec["va"]<=rva<sec["va"]+sec["raw_size"]:
            return sec["raw_ptr"]+(rva-sec["va"])
    return None

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--target",action="append",default=[],help="RVA:LABEL")
    ap.add_argument("--field-offset",action="append",default=[],help="OFFSET:LABEL")
    ap.add_argument("--max-function-size",type=lambda x:int(x,0),default=0x80000)
    args=ap.parse_args()
    targets={int(v.split(":",1)[0],0):v.split(":",1)[1] for v in args.target}
    field_offsets={int(v.split(":",1)[0],0):v.split(":",1)[1] for v in args.field_offset}
    from capstone import Cs,CS_ARCH_X86,CS_MODE_64
    from capstone.x86 import X86_OP_MEM, X86_REG_RIP
    args.out.mkdir(parents=True,exist_ok=True)
    with args.binary.open("rb") as f:
      mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
      try:
        image_base,image_size,headers_size,ex_rva,ex_size,sections=parse_pe(mm)
        ex_off=rva_to_raw(ex_rva,headers_size,sections)
        if not ex_rva or not ex_size or ex_off is None: raise SystemExit("PE Exception Directory unavailable")
        runtime=[]
        for off in range(ex_off,min(ex_off+ex_size,len(mm))-11,12):
            begin,end,unwind=struct.unpack_from("<III",mm,off)
            if begin<end<=image_size and unwind<image_size and any(
                x["executable"] and x["va"]<=begin<x["va"]+max(x["virtual_size"],x["raw_size"]) for x in sections):
                runtime.append((begin,end,unwind))
        runtime.sort()
        md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True
        refs=[]; functions=set(); decoded=0; skipped=0
        for begin,end,unwind in runtime:
            size=end-begin
            if size>args.max_function_size:
                skipped+=1; continue
            raw=rva_to_raw(begin,headers_size,sections)
            if raw is None or raw+size>len(mm): continue
            decoded+=1
            code=mm[raw:raw+size]
            for ins in md.disasm(code,image_base+begin):
                for op in ins.operands:
                    if op.type!=X86_OP_MEM: continue
                    label=None; target_rva=None; kind=None
                    if op.mem.base==X86_REG_RIP:
                        target=ins.address+ins.size+op.mem.disp
                        target_rva=target-image_base
                        if target_rva in targets:
                            label=targets[target_rva]; kind="RIP_RELATIVE_GLOBAL"
                    elif op.mem.disp in field_offsets:
                        target_rva=op.mem.disp
                        label=field_offsets[target_rva]; kind="STRUCT_FIELD_DISPLACEMENT"
                    if label is not None:
                        functions.add(begin)
                        refs.append({
                          "from_rva":f"0x{ins.address-image_base:X}",
                          "target_rva":f"0x{target_rva:X}",
                          "target_name":label,
                          "kind":kind,
                          "base_register":ins.reg_name(op.mem.base),
                          "index_register":ins.reg_name(op.mem.index),
                          "displacement":op.mem.disp,
                          "caller_function_rva":f"0x{begin:X}",
                          "caller_function_end_rva":f"0x{end:X}",
                          "instruction":ins.mnemonic+" "+ins.op_str
                        })
        refs.sort(key=lambda x:(int(x["caller_function_rva"],16),int(x["from_rva"],16)))
        (args.out/"xg-model-data-xrefs.json").write_text(json.dumps(refs,indent=2),encoding="utf-8")
        with (args.out/"xg-model-data-xrefs.tsv").open("w",encoding="utf-8") as out:
            out.write("from_rva\ttarget_rva\ttarget_name\tkind\tbase_register\tindex_register\tdisplacement\tcaller_function_rva\tcaller_function_end_rva\tinstruction\n")
            for x in refs:
                out.write("\t".join(str(x[k]) for k in ("from_rva","target_rva","target_name","kind","base_register","index_register","displacement","caller_function_rva","caller_function_end_rva","instruction"))+"\n")
        summary={"runtime_functions":len(runtime),"decoded_functions":decoded,"skipped_oversize":skipped,
                 "reference_count":len(refs),"unique_functions":len(functions),
                 "targets":targets,"field_offsets":{hex(k):v for k,v in field_offsets.items()}}
        (args.out/"xg-model-data-summary.json").write_text(json.dumps(summary,indent=2),encoding="utf-8")
        print(json.dumps(summary,indent=2))
        if not refs: raise SystemExit("No matching xrefs found")
      finally: mm.close()
if __name__=="__main__": main()
