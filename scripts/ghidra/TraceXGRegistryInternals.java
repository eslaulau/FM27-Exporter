// Narrow decompilation of the XG feature registry registration chain.
import java.io.File;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import ghidra.app.cmd.disassemble.DisassembleCommand;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.address.AddressSet;
import ghidra.program.model.address.AddressSetView;
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.listing.InstructionIterator;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.Reference;

public class TraceXGRegistryInternals extends GhidraScript {
    private static final long WINDOW=0x10000L;
    private static final int MAX_CALLERS=48;
    private static final int MAX_CALLEES=64;
    private final Map<Long,String> seeds=new LinkedHashMap<>();
    private final Map<Long,Function> seen=new LinkedHashMap<>();
    {
        seeds.put(0x4bf94c0L,"XG_REGISTRY_SINGLETON_INITIALIZER");
        seeds.put(0x4c13940L,"XG_REGISTRY_SINGLETON_RESET");
        seeds.put(0x4bf9590L,"XG_REGISTRY_CONFIG_READY_PREDICATE");
        seeds.put(0x4bf9df0L,"XG_REGISTRY_PREPARE");
        seeds.put(0x4bf9ae0L,"XG_REGISTRY_CONFIG_SOURCE_IMPORT");
        seeds.put(0x4bf95d0L,"XG_MODEL_REGISTRATION_HELPER_A");
        seeds.put(0x4bf9610L,"XG_MODEL_REGISTRATION_HELPER_B");
        seeds.put(0x4bf9680L,"XG_MODEL_REGISTRATION_HELPER_C");
        seeds.put(0x4bf96c0L,"XG_MODEL_REGISTRATION_HELPER_D");
        seeds.put(0x4bf95a0L,"XG_MODEL_REGISTRATION_HELPER_E");
        seeds.put(0x4bf9700L,"XG_MODEL_REGISTRATION_HELPER_F");
        seeds.put(0x4bf9fc0L,"XG_REGISTRY_PREINITIALIZATION");
        seeds.put(0x4c35210L,"XG_REGISTRY_CONTEXT_SETUP");
        seeds.put(0x4c13ac0L,"XG_REGISTRY_CONTAINER_FREE_A");
        seeds.put(0x4c13b40L,"XG_REGISTRY_CONTAINER_FREE_B");
        seeds.put(0x4c13bc0L,"XG_REGISTRY_CONTAINER_FREE_C");
        seeds.put(0x4997df0L,"XG_REGISTRY_OBJECT_ALLOCATOR");
        seeds.put(0x4997cf0L,"XG_REGISTRY_OBJECT_FREE");
        seeds.put(0x180121a60L,"XG_REGISTRY_EXTERNAL_CONFIG_LOOKUP");
    }
    private Function ensure(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NOT_EXECUTABLE\t"+name+"\t"+entry); return null;
        }
        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f==null) f=currentProgram.getFunctionManager().getFunctionContaining(entry);
        if(f!=null) { seen.put(rva,f); return f; }
        Address end=entry.add(WINDOW);
        if(end.compareTo(block.getEnd())>0) end=block.getEnd();
        DisassembleCommand cmd=new DisassembleCommand(entry,new AddressSet(entry,end),true);
        cmd.applyTo(currentProgram,monitor);
        AddressSetView decoded=cmd.getDisassembledAddressSet();
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(decoded,true);
        while(it.hasNext()) {
            Instruction ins=it.next(); body.add(ins.getMinAddress(),ins.getMaxAddress());
        }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            summary.println("DECODE_TOO_SMALL\t"+name+"\t"+entry+"\t"+cmd.getStatusMsg()); return null;
        }
        Function created=currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
        if(created!=null) seen.put(rva,created);
        return created;
    }
    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x18000L) return 50;
        if(n>0x6000L) return 32;
        if(n>0x2000L) return 22;
        return 15;
    }
    private void decomp(Function f,String label,DecompInterface d,PrintWriter out) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,timeout(f),monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }
    private Set<Long> directCallees(Function f,PrintWriter refs) {
        Set<Long> result=new LinkedHashSet<>();
        InstructionIterator it=currentProgram.getListing().getInstructions(f.getBody(),true);
        while(it.hasNext()) {
            Instruction ins=it.next();
            for(Reference ref:currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                if(!ref.getReferenceType().isCall()) continue;
                try {
                    long rva=ref.getToAddress().subtract(currentProgram.getImageBase());
                    refs.println("CALL\tFROM=0x"+Long.toHexString(ins.getAddress().subtract(currentProgram.getImageBase()))+
                        "\tTO=0x"+Long.toHexString(rva)+"\tPARENT=0x"+Long.toHexString(f.getEntryPoint().subtract(currentProgram.getImageBase())));
                    if(rva>=0 && rva<=0xffffffffL) result.add(rva);
                } catch(Exception ignored) {}
            }
        }
        return result;
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-directory");
        File dir=new File(args[0]); dir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(dir,"xg-registry-internals-summary.txt"),"UTF-8");
        PrintWriter decompOut=new PrintWriter(new File(dir,"xg-registry-internals-decompilations.txt"),"UTF-8");
        PrintWriter refs=new PrintWriter(new File(dir,"xg-registry-internals-xrefs.txt"),"UTF-8");
        // Runtime singleton/config globals; these may appear zero in static BSS.
        long[] globals={0x587e358L,0x587e3e8L,0x587e3f0L,0x587e400L};
        for(long rva:globals) {
            Address a=currentProgram.getImageBase().add(rva);
            byte[] b=new byte[0x50];
            try {
                currentProgram.getMemory().getBytes(a,b);
                summary.println("GLOBAL_DUMP RVA=0x"+Long.toHexString(rva)+" VA="+a);
                for(int i=0;i<b.length;i+=8) {
                    long v=0;
                    for(int j=7;j>=0;j--) v=(v<<8)|(b[i+j]&0xffL);
                    summary.println(String.format("  +0x%02X QWORD=0x%016X",i,v));
                }
            } catch(Exception ex) {
                summary.println("GLOBAL_DUMP_ERROR RVA=0x"+Long.toHexString(rva)+" "+ex.getMessage());
            }
        }
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        Map<Long,Function> seedFunctions=new LinkedHashMap<>();
        Set<Long> callees=new LinkedHashSet<>(),callers=new LinkedHashSet<>();
        for(Map.Entry<Long,String> e:seeds.entrySet()) {
            Function f=ensure(e.getKey(),e.getValue(),summary);
            if(f==null) continue;
            seedFunctions.put(e.getKey(),f);
            decomp(f,e.getValue(),d,decompOut);
            callees.addAll(directCallees(f,refs));
            java.util.Iterator<Reference> it=currentProgram.getReferenceManager().getReferencesTo(f.getEntryPoint());
            while(it.hasNext()) {
                Reference ref=it.next();
                if(!ref.getReferenceType().isCall()) continue;
                Function parent=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                if(parent!=null) callers.add(parent.getEntryPoint().subtract(currentProgram.getImageBase()));
            }
        }
        int n=0;
        for(long r:callers) {
            if(n++>=MAX_CALLERS) break;
            if(seedFunctions.containsKey(r)) continue;
            Function f=ensure(r,"XG_REGISTRY_INTERNAL_CALLER_"+Long.toHexString(r),summary);
            if(f!=null) decomp(f,"INCOMING_CALLER",d,decompOut);
        }
        n=0;
        for(long r:callees) {
            if(n++>=MAX_CALLEES) break;
            if(seedFunctions.containsKey(r)||callers.contains(r)) continue;
            Function f=ensure(r,"XG_REGISTRY_INTERNAL_CALLEE_"+Long.toHexString(r),summary);
            if(f!=null) decomp(f,"DIRECT_CALLEE",d,decompOut);
        }
        summary.println("SEEDS="+seedFunctions.size());
        summary.println("INCOMING_CALLERS="+callers.size());
        summary.println("DIRECT_CALLEES="+callees.size());
        d.dispose(); summary.close(); decompOut.close(); refs.close();
    }
}
