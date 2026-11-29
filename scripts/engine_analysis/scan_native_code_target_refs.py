#!/usr/bin/env python3
"""Find code/data references to an FM27 native function RVA in the packaged PE image."""
from __future__ import annotations
import argparse, json, mmap, struct
from pathlib import Path

def parse_pe(mm):
    if mm[:2] != b"MZ": raise ValueError("not PE")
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

def section_for_raw(off,sections):
    for s in sections:
        if s["raw_ptr"]<=off<s["raw_ptr"]+s["raw_size"]:
            return s["name"],s["va"]+(off-s["raw_ptr"]),s["executable"]
    return "headers",off,False

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--target-rva",type=lambda x:int(x,0),required=True)
    ap.add_argument("--max-function-size",type=lambda x:int(x,0),default=0x80000)
    args=ap.parse_args()
    from capstone import Cs,CS_ARCH_X86,CS_MODE_64,CS_GRP_CALL
    from capstone.x86 import X86_OP_IMM,X86_OP_MEM,X86_REG_RIP
    args.out.mkdir(parents=True,exist_ok=True)
    with args.binary.open("rb") as f:
      mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
      try:
        base,image_size,headers,ex_rva,ex_size,sections=parse_pe(mm)
        target=base+args.target_rva
        md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True
        runtime=[]
        exoff=rva_to_raw(ex_rva,headers,sections)
        if exoff is None: raise SystemExit("Exception directory missing")
        for off in range(exoff,min(exoff+ex_size,len(mm))-11,12):
            begin,end,unwind=struct.unpack_from("<III",mm,off)
            if begin<end<=image_size and unwind<image_size and any(
              s["executable"] and s["va"]<=begin<s["va"]+max(s["virtual_size"],s["raw_size"]) for s in sections):
                runtime.append((begin,end,unwind))
        runtime.sort()
        direct=[]; rip=[]; decoded=0; skipped=0; function_entries=set()
        for begin,end,unwind in runtime:
            size=end-begin
            if size>args.max_function_size:
                skipped+=1; continue
            raw=rva_to_raw(begin,headers,sections)
            if raw is None or raw+size>len(mm): continue
            decoded+=1
            for ins in md.disasm(mm[raw:raw+size],base+begin):
                hit_call=False
                for op in ins.operands:
                    if op.type==X86_OP_IMM and op.imm==target:
                        if CS_GRP_CALL in ins.groups:
                            direct.append({"caller_rva":hex(begin),"instruction_rva":hex(ins.address-base),
                              "instruction":ins.mnemonic+" "+ins.op_str,"target_va":hex(target)})
                            function_entries.add(begin); hit_call=True
                        else:
                            rip.append({"caller_rva":hex(begin),"instruction_rva":hex(ins.address-base),
                              "kind":"IMMEDIATE_ADDRESS","instruction":ins.mnemonic+" "+ins.op_str})
                            function_entries.add(begin)
                    elif op.type==X86_OP_MEM and op.mem.base==X86_REG_RIP:
                        actual=ins.address+ins.size+op.mem.disp
                        if actual==target:
                            rip.append({"caller_rva":hex(begin),"instruction_rva":hex(ins.address-base),
                              "kind":"RIP_RELATIVE_MEMORY","instruction":ins.mnemonic+" "+ins.op_str})
                            function_entries.add(begin)
        qword=struct.pack("<Q",target)
        dword=struct.pack("<I",args.target_rva)
        raw_hits=[]
        for patt,kind in ((qword,"ABSOLUTE_VA_QWORD"),(dword,"RVA_DWORD")):
            pos=0
            while True:
                idx=mm.find(patt,pos)
                if idx<0: break
                sec,rva,ex=section_for_raw(idx,sections)
                raw_hits.append({"kind":kind,"raw_offset":hex(idx),"section":sec,"section_executable":ex,
                                 "rva":hex(rva),"va":hex(base+rva)})
                pos=idx+1
        raw_hits.sort(key=lambda x:(x["kind"],x["section"],int(x["raw_offset"],16)))
        # Classify raw RVA matches: capture surrounding bytes and test whether the
        # virtual address falls inside any PE runtime-function body.
        for hit in raw_hits:
            raw_off=int(hit["raw_offset"],16)
            hit["context_hex"]=mm[max(0,raw_off-32):min(len(mm),raw_off+36)].hex(" ")
            hit["runtime_function_owner"]=None
            hit_rva=int(hit["rva"],16)
            for begin,end,unwind in runtime:
                if begin<=hit_rva<end:
                    hit["runtime_function_owner"]={"begin_rva":hex(begin),"end_rva":hex(end),
                        "unwind_info_rva":hex(unwind),"offset_from_entry":hex(hit_rva-begin)}
                    break
        result={"target_rva":hex(args.target_rva),"target_va":hex(target),
                "runtime_functions":len(runtime),"decoded_functions":decoded,"skipped_oversize":skipped,
                "direct_calls":direct,"instruction_address_refs":rip,
                "unique_code_callers":sorted(hex(x) for x in function_entries),"raw_data_hits":raw_hits}
        (args.out/"target-reference-report.json").write_text(json.dumps(result,indent=2),encoding="utf-8")
        with (args.out/"target-reference-summary.txt").open("w",encoding="utf-8") as out:
            out.write(json.dumps({k:v for k,v in result.items() if k not in ("raw_data_hits","direct_calls","instruction_address_refs")},indent=2))
            out.write("\n\nDIRECT CALLS\n"+json.dumps(direct,indent=2))
            out.write("\n\nINSTRUCTION ADDRESS REFS\n"+json.dumps(rip,indent=2))
            out.write("\n\nRAW DATA HITS\n"+json.dumps(raw_hits,indent=2))
        print(json.dumps({"target_rva":hex(args.target_rva),"runtime_functions":len(runtime),
          "decoded_functions":decoded,"skipped_oversize":skipped,"direct_call_count":len(direct),
          "instruction_ref_count":len(rip),"raw_hit_count":len(raw_hits),
          "sections":sorted(set(x["section"] for x in raw_hits))},indent=2))
      finally: mm.close()
if __name__=="__main__": main()
