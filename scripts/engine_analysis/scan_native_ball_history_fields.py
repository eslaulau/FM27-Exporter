#!/usr/bin/env python3
"""Scan native MATCH_BALL-associated history/sample subobject fields.

This does not assume these offsets are fields on the outer MATCH_BALL object:
the current decomp shows they are accessed through the sample/history subobject
pointed to by the MATCH_BALL instance. It maps exact memory displacement hits
to PE .pdata runtime functions and exports Ghidra-compatible caller rows.
"""
from __future__ import annotations
import argparse, bisect, json, mmap, struct
from collections import defaultdict
from pathlib import Path

def parse_pe(mm):
    if mm[:2] != b"MZ": raise ValueError("not an MZ image")
    peoff=struct.unpack_from("<I",mm,0x3c)[0]
    if mm[peoff:peoff+4] != b"PE\0\0": raise ValueError("PE signature missing")
    coff=peoff+4
    machine,nsects,_,_,_,opt_size,_=struct.unpack_from("<HHIIIHH",mm,coff)
    opt=coff+20
    if struct.unpack_from("<H",mm,opt)[0] != 0x20B: raise ValueError("expected PE32+")
    image_base=struct.unpack_from("<Q",mm,opt+24)[0]
    image_size=struct.unpack_from("<I",mm,opt+56)[0]
    headers=struct.unpack_from("<I",mm,opt+60)[0]
    ex_rva,ex_size=struct.unpack_from("<II",mm,opt+112+24)
    sections=[]
    sh=opt+opt_size
    for i in range(nsects):
        off=sh+i*40
        name=mm[off:off+8].split(b"\0",1)[0].decode("ascii","replace")
        vs,va,rs,rp=struct.unpack_from("<IIII",mm,off+8)
        flags=struct.unpack_from("<I",mm,off+36)[0]
        sections.append({"name":name,"va":va,"virtual_size":vs,"raw_size":rs,
                         "raw_ptr":rp,"executable":bool(flags&0x20000000)})
    return image_base,image_size,headers,ex_rva,ex_size,sections

def rva_to_raw(rva,headers,sections):
    if rva<headers:return rva
    for s in sections:
        if s["va"]<=rva<s["va"]+s["raw_size"]:
            return s["raw_ptr"]+rva-s["va"]
    return None

def parse_field(v):
    if ":" not in v: raise argparse.ArgumentTypeError("field format is 0xOFFSET:LABEL")
    off,label=v.split(":",1)
    try: n=int(off,0)
    except ValueError as e: raise argparse.ArgumentTypeError(str(e))
    if n<0 or n>0x7fffffff or not label:
        raise argparse.ArgumentTypeError("invalid field offset/label")
    return n,label

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--binary",type=Path,required=True)
    ap.add_argument("--out",type=Path,required=True)
    ap.add_argument("--field",action="append",type=parse_field,required=True)
    ap.add_argument("--max-function-size",type=lambda x:int(x,0),default=0x20000)
    args=ap.parse_args()
    fields=dict(args.field)
    if len(fields)!=len(args.field): raise SystemExit("duplicate field offset")
    try:
        from capstone import Cs,CS_ARCH_X86,CS_MODE_64,CS_OP_MEM
    except ImportError as e: raise SystemExit("pip install capstone==5.0.6") from e
    args.out.mkdir(parents=True,exist_ok=True)

    with args.binary.open("rb") as f:
        mm=mmap.mmap(f.fileno(),0,access=mmap.ACCESS_READ)
        try:
            image_base,image_size,headers,ex_rva,ex_size,sections=parse_pe(mm)
            ex_off=rva_to_raw(ex_rva,headers,sections)
            if ex_off is None or ex_size<12: raise SystemExit("PE Exception Directory missing")
            runtime=[]
            for off in range(ex_off,min(ex_off+ex_size,len(mm))-11,12):
                b,e,u=struct.unpack_from("<III",mm,off)
                if b<e<=image_size:
                    runtime.append((b,e,u))
            runtime.sort()
            starts=[x[0] for x in runtime]
            ranges={b:(e,u) for b,e,u in runtime}

            # Search only executable sections for exact displacement bytes, then
            # decode only their containing functions.
            candidates=defaultdict(set)
            raw_hits=0
            import bisect as bis
            for sec in sections:
                if not sec["executable"] or sec["raw_size"]<4: continue
                lo=sec["raw_ptr"]; hi=min(lo+sec["raw_size"],len(mm))
                for disp in fields:
                    pat=struct.pack("<I",disp)
                    pos=mm.find(pat,lo,hi)
                    while pos!=-1:
                        rva=sec["va"]+pos-sec["raw_ptr"]
                        i=bis.bisect_right(starts,rva)-1
                        if i>=0:
                            b,e,u=runtime[i]
                            if b<=rva<e:
                                candidates[b].add(disp); raw_hits+=1
                        pos=mm.find(pat,pos+1,hi)

            md=Cs(CS_ARCH_X86,CS_MODE_64); md.detail=True; md.skipdata=True
            hits=[]
            per_func=defaultdict(lambda:{"fields":set(),"reads":0,"writes":0,"bases":defaultdict(set)})
            scanned=0; scanned_bytes=0
            for b,offs in candidates.items():
                e,u=ranges[b]; size=e-b
                if size<=0 or size>args.max_function_size: continue
                raw=rva_to_raw(b,headers,sections)
                if raw is None or raw+size>len(mm): continue
                scanned+=1; scanned_bytes+=size
                for ins in md.disasm(mm[raw:raw+size],image_base+b):
                    if ins.id==0: continue
                    for op in ins.operands:
                        if op.type!=CS_OP_MEM or op.mem.disp not in fields: continue
                        disp=op.mem.disp
                        access=getattr(op,"access",0)
                        mode=("R" if access&1 else "")+("W" if access&2 else "") or "?"
                        base=ins.reg_name(op.mem.base) if op.mem.base else ""
                        rva=ins.address-image_base
                        hits.append({
                          "field_offset":f"0x{disp:X}","field_label":fields[disp],
                          "access":mode,"base_register":base,"from_rva":f"0x{rva:X}",
                          "function_start_rva":f"0x{b:X}","function_end_rva":f"0x{e:X}",
                          "instruction":ins.mnemonic+" "+ins.op_str,"unwind_info_rva":f"0x{u:X}"
                        })
                        x=per_func[b]; x["fields"].add(disp)
                        if "R" in mode:x["reads"]+=1
                        if "W" in mode:x["writes"]+=1
                        x["bases"][base].add(disp)

            hits.sort(key=lambda x:(int(x["function_start_rva"],16),
                                    int(x["from_rva"],16),int(x["field_offset"],16)))
            (args.out/"ball-history-field-xrefs.json").write_text(json.dumps(hits,indent=2),encoding="utf-8")
            with (args.out/"ball-history-field-xrefs.tsv").open("w",encoding="utf-8") as o:
                o.write("field_offset\tfield_label\taccess\tbase_register\tfrom_rva\tfunction_start_rva\tfunction_end_rva\tinstruction\tunwind_info_rva\n")
                for x in hits:
                    o.write("\t".join(x[k] for k in ("field_offset","field_label","access","base_register","from_rva","function_start_rva","function_end_rva","instruction","unwind_info_rva"))+"\n")
            # Compatible with DecompileMovementXrefFunctions.java; one synthetic row
            # per instruction. The script consumes the enclosing function bounds.
            with (args.out/"ball-history-field-xrefs-ghidra.tsv").open("w",encoding="utf-8") as o:
                o.write("from_rva\tto_rva\treference_kind\ttarget_name\tinstruction_pattern\tcaller_function_rva\tcaller_function_end_rva\tunwind_info_rva\n")
                for x in hits:
                    o.write("\t".join((x["from_rva"],x["field_offset"],x["access"]+"_FIELD",
                        x["field_label"],x["instruction"],x["function_start_rva"],
                        x["function_end_rva"],x["unwind_info_rva"]))+"\n")
            ranked=[]
            for b,x in per_func.items():
                e,u=ranges[b]
                ranked.append({"function_start_rva":f"0x{b:X}","function_end_rva":f"0x{e:X}",
                    "field_count":len(x["fields"]),"read_count":x["reads"],"write_count":x["writes"],
                    "field_offsets":[f"0x{v:X}" for v in sorted(x["fields"])],
                    "field_labels":[fields[v] for v in sorted(x["fields"])],
                    "base_register_groups":{k:[f"0x{v:X}" for v in sorted(vs)] for k,vs in x["bases"].items()}})
            ranked.sort(key=lambda x:(-x["field_count"],-x["write_count"],-x["read_count"],int(x["function_start_rva"],16)))
            (args.out/"ball-history-field-functions.json").write_text(json.dumps(ranked,indent=2),encoding="utf-8")
            with (args.out/"ball-history-field-functions.tsv").open("w",encoding="utf-8") as o:
                o.write("function_start_rva\tfunction_end_rva\tfield_count\tread_count\twrite_count\tfield_offsets\tfield_labels\n")
                for x in ranked:
                    o.write("\t".join((x["function_start_rva"],x["function_end_rva"],str(x["field_count"]),
                        str(x["read_count"]),str(x["write_count"]),",".join(x["field_offsets"]),
                        ",".join(x["field_labels"])))+"\n")
            summary={"image_base":f"0x{image_base:X}","runtime_function_count":len(runtime),
                "field_count":len(fields),"candidate_functions":len(candidates),
                "raw_displacement_hits":raw_hits,"scanned_functions":scanned,
                "scanned_function_bytes":scanned_bytes,"field_accesses":len(hits),
                "unique_functions_with_accesses":len(per_func),
                "fields":{f"0x{k:X}":v for k,v in fields.items()},
                "top_functions":ranked[:80]}
            (args.out/"ball-history-field-summary.json").write_text(json.dumps(summary,indent=2),encoding="utf-8")
            print(json.dumps({k:v for k,v in summary.items() if k!="top_functions"},indent=2))
            if not hits: raise SystemExit("no ball history/sample field accesses found")
        finally:
            mm.close()

if __name__=="__main__": main()
