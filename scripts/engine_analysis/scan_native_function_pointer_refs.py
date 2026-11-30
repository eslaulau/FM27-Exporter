#!/usr/bin/env python3
"""Trace direct and static function-pointer references for a small target set in FM27 PE."""
from __future__ import annotations
import argparse, csv, mmap, struct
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
    ap.add_argument("--target",action="append",required=True)
    a=ap.parse_args()
    try:
        from capstone import Cs,CS_ARCH_X86,CS_MODE_64
        from capstone.x86 import X86_OP_IMM,X86_OP_MEM,X86_REG_RIP
    except ImportError as e:
        raise SystemExit("pip install capstone==5.0.6") from e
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
        # Search non-executable data for absolute VA or RVA function pointers.
        slots={}
        for s in sections:
            if s["executable"] or s["raw_size"]<8: continue
            start=s["raw_ptr"]; end=min(start+s["raw_size"],len(mm))
            for off in range((start+7)&~7,end-7,8):
                value=struct.unpack_from("<Q",mm,off)[0]
                for target in targets:
                    rva=target-image_base
                    if value==target or value==rva:
                        slot_va=image_base+s["va"]+(off-start)
                        slots.setdefault(slot_va,set()).add(target)
        md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True
        rows=[]
        caller_seeds=set()
        direct_counts={t:0 for t in targets}
        slot_counts={t:0 for t in targets}
        for begin,end,_ in runtime:
            raw=rva_to_raw(begin,headers_size,sections)
            if raw is None or raw+end-begin>len(mm): continue
            code=mm[raw:raw+end-begin]
            if b"\xe8" not in code and not slots: continue
            for ins in md.disasm(code,image_base+begin):
                for op in ins.operands:
                    if op.type==X86_OP_IMM:
                        value=op.imm & 0xffffffffffffffff
                        if value in targets:
                            rows.append(("IMM_REF",value,ins.address,image_base+begin,ins.mnemonic,ins.op_str))
                            caller_seeds.add(image_base+begin)
                    elif op.type==X86_OP_MEM:
                        eff=None
                        if op.mem.base==X86_REG_RIP:
                            eff=ins.address+ins.size+op.mem.disp
                        elif op.mem.base==0 and op.mem.index==0:
                            eff=op.mem.disp & 0xffffffffffffffff
                        if eff is not None and eff in slots:
                            for target in slots[eff]:
                                kind="INDIRECT_CALL" if ins.mnemonic=="call" else "PTR_SLOT_REF"
                                rows.append((kind,target,ins.address,image_base+begin,ins.mnemonic,f"{ins.op_str} [slot=0x{eff:X}]"))
                                caller_seeds.add(image_base+begin)
                                slot_counts[target]+=1
                if ins.mnemonic=="call" and ins.operands and ins.operands[0].type==X86_OP_IMM:
                    dest=ins.operands[0].imm
                    if dest in targets:
                        rows.append(("DIRECT_CALL",dest,ins.address,image_base+begin,ins.mnemonic,ins.op_str))
                        caller_seeds.add(image_base+begin)
                        direct_counts[dest]+=1
        with (a.out/"native-function-dispatch-refs.tsv").open("w",newline="",encoding="utf-8") as fp:
            w=csv.writer(fp,delimiter="\t")
            w.writerow(["kind","target_va","site_va","function_va","mnemonic","operands"])
            for kind,t,site,fn,mn,ops in sorted(rows,key=lambda x:(x[1],x[3],x[2],x[0])):
                w.writerow([kind,f"0x{t:X}",f"0x{site:X}",f"0x{fn:X}",mn,ops])
        (a.out/"function-pointer-caller-seeds.txt").write_text(
            "".join(f"0x{x:X}\n" for x in sorted(caller_seeds)),encoding="utf-8")
        with (a.out/"pointer-scan-summary.txt").open("w",encoding="utf-8") as fp:
            fp.write(f"IMAGE_BASE=0x{image_base:X}\nRUNTIME_FUNCTIONS={len(runtime)}\n")
            fp.write(f"STATIC_POINTER_SLOTS={len(slots)}\nREFERENCE_ROWS={len(rows)}\n")
            for t in sorted(targets):
                fp.write(f"TARGET=0x{t:X} DIRECT_CALLS={direct_counts[t]} POINTER_SLOT_REFS={slot_counts[t]}\n")
            for slot,ts in sorted(slots.items()):
                for t in sorted(ts): fp.write(f"POINTER_SLOT=0x{slot:X} TARGET=0x{t:X}\n")
            fp.write("CALLER_SEEDS="+",".join(f"0x{x:X}" for x in sorted(caller_seeds))+"\n")
        print((a.out/"pointer-scan-summary.txt").read_text())
      finally:
        mm.close()

if __name__=="__main__": main()
