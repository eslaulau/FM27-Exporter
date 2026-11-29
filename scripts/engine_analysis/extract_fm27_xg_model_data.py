#!/usr/bin/env python3
"""Extract and decode the expected_goals/models records in an FM27 simatch.fmf archive."""
from __future__ import annotations
import argparse, hashlib, json, re, struct, subprocess
from pathlib import Path

DIVISOR = 10_000_000.0  # game_plugin.dll RVA 0x4EE9D98, IEEE-754 float32
MAGIC = bytes.fromhex("28b52ffd")
VERSION = re.compile(r"^(\d+)_(\d+)_(\d+)_(\d+)$")

def zstd(frame: bytes, label: str) -> bytes:
    p = subprocess.run(["zstd","-d","-q","-c"],input=frame,stdout=subprocess.PIPE,stderr=subprocess.PIPE)
    if p.returncode:
        raise ValueError(f"zstd error in {label}: {p.stderr.decode(errors='replace')}")
    return p.stdout

def manifest(data: bytes):
    ptr = struct.unpack_from("<Q",data,9)[0]
    if data[ptr+9:ptr+18] != b"\x02\x01fmf.\x08\x00\x00":
        raise ValueError("unexpected FMF embedded manifest signature")
    raw = zstd(data[ptr+18:],"manifest")
    pos=0; entries=[]
    def u32():
        nonlocal pos
        v=struct.unpack_from("<I",raw,pos)[0]; pos+=4; return v
    def string():
        nonlocal pos
        n=u32(); s=raw[pos:pos+n].decode("utf-8"); pos+=n; return s
    def directory(path):
        nonlocal pos
        for _ in range(u32()):
            name,ext=string(),string()
            off,stored,plain,m1,m2=struct.unpack_from("<QQQQQ",raw,pos); pos+=40
            entries.append({"path":f"{path}/{name}{ext}","offset":off+26,"stored":stored,"plain":plain})
        for _ in range(u32()):
            directory(path+"/"+string())
    root=string(); directory(root)
    if root!="simatch" or pos!=len(raw): raise ValueError(f"bad manifest root/length: {root} {pos}/{len(raw)}")
    return raw,entries

def member(data,m):
    p=m["offset"]; end=p+m["stored"]; out=bytearray(); chunks=0
    if data[p:p+4]==MAGIC:
        out.extend(zstd(data[p:end],m["path"])); p=end; chunks=1
    else:
        while p<end:
            if end-p<4: raise ValueError(f"short chunk header: {m['path']}")
            n=struct.unpack_from("<I",data,p)[0]; p+=4
            frame=data[p:p+n]
            if n<=0 or p+n>end or frame[:4]!=MAGIC: raise ValueError(f"bad chunk frame: {m['path']}")
            out.extend(zstd(frame,f"{m['path']}#{chunks}")); p+=n; chunks+=1
    if p!=end or len(out)!=m["plain"]: raise ValueError(f"member size mismatch: {m['path']}")
    return bytes(out),chunks

def jsb(data):
    p=0
    def read():
        nonlocal p
        tag=data[p]; p+=1; kind,small=tag&15,tag>>4
        if kind==0: return None
        if kind in (2,7):
            if small: return small-8 if kind==2 else float(small-1)
            fmt="<i" if kind==2 else "<d"; n=struct.calcsize(fmt)
            v=struct.unpack_from(fmt,data,p)[0]; p+=n; return v
        n=small-1 if small else struct.unpack_from("<I",data,p)[0]
        if not small: p+=4
        if kind==8:
            v=data[p:p+n].decode("utf-8"); p+=n; return v
        if kind==9: return [read() for _ in range(n)]
        if kind==10:
            v={}
            for _ in range(n):
                klen=data[p]; p+=1; key=data[p:p+klen].decode("utf-8"); p+=klen
                v[key]=read()
            return v
        raise ValueError(f"unsupported JSB tag={tag:#x} at {p-1:#x}")
    value=read()
    if p!=len(data): raise ValueError(f"JSB tail remains: {len(data)-p} bytes")
    return value

def extract(source: Path):
    data=source.read_bytes(); raw_manifest,entries=manifest(data)
    models={}; meta=[]; configs={}; config_meta=[]
    for m in entries:
        path=m["path"]
        if "/expected_goals/models/" not in path or not path.endswith(".jsb"): continue
        parts=path.split("/")
        if len(parts)!=5: raise ValueError(f"unexpected model path: {path}")
        version,name=parts[3],parts[4]
        if version=="configs":
            payload,chunks=member(data,m); obj=jsb(payload)
            config_name=name.removesuffix(".jsb")
            configs[config_name]={"path":path,"data":obj}
            config_meta.append({"path":path,"plain_size":m["plain"],"stored_size":m["stored"],"chunks":chunks,
                                "decoded_sha256":hashlib.sha256(payload).hexdigest()})
            continue
        if not VERSION.match(version): raise ValueError(f"invalid model folder: {version}")
        if not name.startswith("coefficient_output_"): continue
        payload,chunks=member(data,m); obj=jsb(payload)
        for key in ("coefficients","intercept","shot_type","version_number"):
            if key not in obj: raise ValueError(f"{path}: missing {key}")
        v=[int(x) for x in version.split("_")]
        vn=obj["version_number"]
        if v != [vn["version_year"],vn["version_release"],vn["version_major"],vn["version_minor"]]:
            raise ValueError(f"{path}: folder/version_number mismatch")
        if not isinstance(obj["intercept"],int) or not all(isinstance(x,int) for x in obj["coefficients"].values()):
            raise ValueError(f"{path}: expected signed integer model values")
        model=name.removeprefix("coefficient_output_").removesuffix(".jsb")
        obj["coefficients_normalized"]={k:x/DIVISOR for k,x in obj["coefficients"].items()}
        obj["intercept_normalized"]=obj["intercept"]/DIVISOR
        obj["packed_version_key"]=(v[0]<<24)|(v[1]<<16)|(v[2]<<8)|v[3]
        models.setdefault(version,{})[model]=obj
        meta.append({"path":path,"plain_size":m["plain"],"stored_size":m["stored"],"chunks":chunks,
                     "decoded_sha256":hashlib.sha256(payload).hexdigest()})
    versions=sorted(models,key=lambda s:tuple(map(int,s.split("_"))))
    if len(versions)!=17 or any(len(models[v])!=11 for v in versions) or len(meta)!=187:
        raise ValueError(f"unexpected inventory: versions={len(versions)} files={len(meta)}")
    return {
        "source":source.name,"source_size":len(data),"source_sha256":hashlib.sha256(data).hexdigest(),
        "manifest_size":len(raw_manifest),"manifest_member_count":len(entries),
        "model_version_count":len(versions),"model_file_count":len(meta),
        "coefficient_divisor":{"value":DIVISOR,"native_plugin_rva":"0x4EE9D98","type":"float32"},
        "version_order":versions,
        "model_version_keys":{v:f"0x{((lambda a:(a[0]<<24)|(a[1]<<16)|(a[2]<<8)|a[3])(list(map(int,v.split('_'))))):08X}" for v in versions},
        "models":models,"member_metadata":meta,
        "configs":configs,"config_file_count":len(configs),"config_member_metadata":config_meta,
        "limitations":[
            "Static archive data does not by itself show runtime selection.",
            "The native validator descriptor open_goal_header_visible differs from packaged filename/shot_type open_goal_headers; aliasing is unresolved.",
            "Config JSB members are now included verbatim; their runtime interpretation still requires native parser mapping."
        ]
    }

def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument("simatch_fmf",type=Path); ap.add_argument("output_json",type=Path)
    a=ap.parse_args(); result=extract(a.simatch_fmf)
    a.output_json.parent.mkdir(parents=True,exist_ok=True)
    a.output_json.write_text(json.dumps(result,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    latest=result["version_order"][-1]
    print(json.dumps({"sha256":result["source_sha256"],"manifest_members":result["manifest_member_count"],
      "versions":result["model_version_count"],"files":result["model_file_count"],
      "latest_folder":latest,"latest_key":result["model_version_keys"][latest]},indent=2))
if __name__=="__main__": main()
