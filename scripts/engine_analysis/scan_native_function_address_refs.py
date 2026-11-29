#!/usr/bin/env python3
"""Find data/code references to native function VAs, including indirect-dispatch tables."""
from __future__ import annotations
import argparse, bisect, json, mmap, struct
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

def section_for_rva(rva,sections):
    for s in sections:
        if s["va"] <= rva < s["va"]+max(s["virtual_size"],s["raw_size"]): return s["name"]
    return "?"

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--target",action="append",required=True)
    args=ap.parse_args()
    try:
        from capstone import Cs,CS_ARCH_X86,CS_MODE_64
        from capstone.x86 import X86_OP_IMM,X86_OP_MEM
    except ImportError as e: raise SystemExit("pip install capstone==5.0.6") from e
    targets={int(x,0) for x in args.target}
    args.out.mkdir(parents=True,exist_ok=True)
    with args.binary.open("rb") as f:
      mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
      try:
        image_base,image_size,headers_size,ex_rva,ex_size,sections=parse_pe(mm)
        # Exact absolute pointer and 32-bit RVA occurrences in the image.
        slots=[]
        for target in sorted(targets):
            for kind,needle in (("ABS_QWORD",struct.pack("<Q",target)),
                                ("RVA_DWORD",struct.pack("<I",target-image_base))):
                pos=mm.find(needle)
                while pos!=-1:
                    rva=None; section="headers"
                    for sec in sections:
                        if sec["raw_ptr"] <= pos < sec["raw_ptr"]+sec["raw_size"]:
                            rva=sec["va"]+pos-sec["raw_ptr"]; section=sec["name"]; break
                    slots.append(dict(target_va=f"0x{target:X}",kind=("ABS_QWORD_POINTER_CANDIDATE" if kind=="ABS_QWORD" else "RAW_RVA_DWORD_MATCH"),file_offset=f"0x{pos:X}",
                                      slot_rva=f"0x{rva:X}" if rva is not None else "",
                                      slot_va=f"0x{image_base+rva:X}" if rva is not None else "",
                                      section=section))
                    pos=mm.find(needle,pos+1)
        pointer_vas={int(x["slot_va"],16) for x in slots if x["slot_va"] and x["kind"]=="ABS_QWORD_POINTER_CANDIDATE"}
        runtime=[]
        ex_off=rva_to_raw(ex_rva,headers_size,sections)
        if ex_off is None: raise SystemExit("PE exception directory unavailable")
        for off in range(ex_off,min(ex_off+ex_size,len(mm))-11,12):
            begin,end,unwind=struct.unpack_from("<III",mm,off)
            if begin<end<=image_size and unwind<image_size and any(
              s["executable"] and s["va"]<=begin<s["va"]+max(s["virtual_size"],s["raw_size"]) for s in sections):
                runtime.append((begin,end,unwind))
        runtime.sort()
        md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True
        code_refs=[]
        decoded=0
        for begin,end,_ in runtime:
            raw=rva_to_raw(begin,headers_size,sections)
            if raw is None or raw+end-begin>len(mm): continue
            code=mm[raw:raw+end-begin]
            if not any(b in code for b in (b"\x8d",b"\x8b",b"\xe8")): continue
            decoded+=1
            for ins in md.disasm(code,image_base+begin):
                for op in ins.operands:
                    if op.type==X86_OP_IMM and op.imm in targets:
                        code_refs.append(dict(target_va=f"0x{op.imm:X}",kind="IMM",function_va=f"0x{image_base+begin:X}",
                                              instruction_va=f"0x{ins.address:X}",mnemonic=ins.mnemonic,operands=ins.op_str))
                    elif op.type==X86_OP_MEM and ins.reg_name(op.mem.base)=="rip":
                        effective=ins.address+ins.size+op.mem.disp
                        if effective in pointer_vas:
                            code_refs.append(dict(target_va=next((x["target_va"] for x in slots if x["slot_va"]==f"0x{effective:X}"),""),
                                                  kind="RIP_SLOT_REF",function_va=f"0x{image_base+begin:X}",
                                                  instruction_va=f"0x{ins.address:X}",slot_va=f"0x{effective:X}",
                                                  mnemonic=ins.mnemonic,operands=ins.op_str))
        (args.out/"native-function-address-slots.json").write_text(json.dumps(slots,indent=2),encoding="utf-8")
        (args.out/"native-function-address-code-refs.json").write_text(json.dumps(code_refs,indent=2),encoding="utf-8")
        print(f"pointer_slots={len(slots)} code_refs={len(code_refs)} runtime_functions={len(runtime)} decoded={decoded}")
        for t in sorted(targets):
            print(f"target=0x{t:X} slots={sum(x['target_va']==f'0x{t:X}' for x in slots)} code_refs={sum(x['target_va']==f'0x{t:X}' for x in code_refs)}")
      finally: mm.close()

if __name__=="__main__": main()
