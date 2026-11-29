// Focused Ghidra follow-up for the XG model registry, model keys and constants.
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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

public class TraceXGModelRegistry extends GhidraScript {
    private static final long WINDOW=0x18000L;
    private final Map<Long,Function> seen=new LinkedHashMap<>();
    private Function ensure(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NOT_EXEC\t"+name+"\t"+entry); return null;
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
            summary.println("DECODE_TOO_SMALL\t"+name+"\t"+entry); return null;
        }
        Function created=currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
        if(created!=null) seen.put(rva,created);
        return created;
    }
    private void dumpBlock(long rva,String name,int count,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        out.println("\nDATA "+name+" RVA=0x"+Long.toHexString(rva)+" VA="+a);
        MemoryBlock b=currentProgram.getMemory().getBlock(a);
        if(b==null) { out.println("NO_MEMORY_BLOCK"); return; }
        byte[] bytes=new byte[count];
        try { currentProgram.getMemory().getBytes(a,bytes); }
        catch(Exception ex) { out.println("READ_ERROR "+ex.getMessage()); return; }
        StringBuilder hex=new StringBuilder();
        for(byte x:bytes) hex.append(String.format("%02X ",x&0xff));
        out.println("HEX "+hex.toString());
        ByteBuffer bb=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i+4<=bytes.length;i+=4) {
            int iv=bb.getInt(i);
            out.println(String.format("+0x%02X DWORD=0x%08X FLOAT=%g",i,iv,Float.intBitsToFloat(iv)));
        }
        if(count>=8) {
            long ptr=bb.getLong(0);
            out.println(String.format("QWORD0=0x%016X",ptr));
            if(ptr>=currentProgram.getImageBase().getOffset() &&
               ptr<currentProgram.getImageBase().getOffset()+0x80000000L) {
                out.println("QWORD0_RVA=0x"+Long.toHexString(ptr-currentProgram.getImageBase().getOffset()));
            }
        }
    }
    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x20000) return 55;
        if(n>0x8000) return 38;
        if(n>0x3000) return 26;
        return 18;
    }
    private void decomp(Function f,String label,DecompInterface d,PrintWriter out) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,timeout(f),monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<2) throw new IllegalArgumentException("args: xg-model-data-xrefs.tsv output-dir");
        File xref=new File(args[0]),outDir=new File(args[1]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-registry-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(outDir,"xg-registry-data-dump.txt"),"UTF-8");
        PrintWriter decompOut=new PrintWriter(new File(outDir,"xg-registry-decompilations.txt"),"UTF-8");

        // Global registry pointer and constants used by the score/feature builder.
        dumpBlock(0x587e3e8L,"XG_MODEL_REGISTRY_GLOBAL",0x40,data);
        long[] constants={0x4c5ad40L,0x4c58a74L,0x4c5ed60L,0x4c72e98L,
            0x4e227f0L,0x4c8ca88L,0x4cb3704L,0x4cb3700L,0x4cb36c0L,
            0x4cb36bcL,0x4c5ece4L,0x4c5afdcL,0x4f937dcL,0x4f937f0L,
            0x4f938c8L,0x4f938ccL,0x4f938d0L};
        for(long c:constants) dumpBlock(c,"XG_MODEL_CONSTANT",0x10,data);

        Set<Long> callerRvas=new LinkedHashSet<>();
        try(BufferedReader br=new BufferedReader(new FileReader(xref))) {
            String line; boolean header=true;
            while((line=br.readLine())!=null) {
                if(header) { header=false; continue; }
                String[] p=line.split("\\t",-1);
                if(p.length<10) continue;
                try {
                    long rva=Long.parseUnsignedLong(p[7].replace("0x",""),16);
                    callerRvas.add(rva);
                } catch(Exception ignored) {}
            }
        }
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={0x4bf94c0L,0x4c13940L,0x4bf8010L,0x15050L,0x170a0L,
            0x80320L,0x610a990L,0x4c01760L,0x47c9d50L};
        String[] labels={"XG_REGISTRY_SINGLETON_INITIALIZER","XG_REGISTRY_SINGLETON_RESET_OR_DESTROY",
            "XG_REGISTRY_CONFIGURATION_CONTEXT_CALLER","XG_FEATURE_BUILDER","XG_LOGISTIC_FEATURE_EVALUATOR",
            "XG_EVENT_RECORD_SETUP","XG_TO_PLAYER_ACTION_ADAPTER","XG_BLANK_RECORD_CREATOR",
            "XG_COLLECTION_TICK_UPDATE"};
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],labels[i],summary);
            if(f!=null) { decomp(f,labels[i],d,decompOut); count++; }
        }
        // Decompile direct incoming CALL callers of the registry lifecycle functions first.
        Set<Long> priorityCallers=new LinkedHashSet<>();
        for(long seed:new long[]{0x4bf94c0L,0x4c13940L}) {
            Address target=currentProgram.getImageBase().add(seed);
            java.util.Iterator<Reference> refs=currentProgram.getReferenceManager().getReferencesTo(target);
            while(refs.hasNext()) {
                Reference ref=refs.next();
                if(ref.getReferenceType().isCall()) {
                    Function caller=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                    if(caller!=null) priorityCallers.add(caller.getEntryPoint().subtract(currentProgram.getImageBase()));
                }
            }
        }
        int priorityCount=0;
        for(long r:priorityCallers) {
            if(priorityCount++>=40) break;
            Function f=ensure(r,"XG_REGISTRY_LIFECYCLE_CALLER_"+Long.toHexString(r),summary);
            if(f!=null) { decomp(f,"DIRECT_CALLER_OF_REGISTRY_LIFECYCLE",d,decompOut); count++; }
        }
        int callerCount=0;
        for(long r:callerRvas) {
            if(callerCount++>=40) break;
            if(seen.containsKey(r)) continue;
            Function f=ensure(r,"XG_REGISTRY_GLOBAL_OR_MODEL_KEY_CALLER_"+Long.toHexString(r),summary);
            if(f!=null) { decomp(f,"GLOBAL_OR_MODEL_KEY_REFERENCE",d,decompOut); count++; }
        }
        summary.println("UNIQUE_DATAREF_CALLERS="+callerRvas.size());
        summary.println("DECOMPILED_FUNCTIONS="+count);
        d.dispose(); summary.close(); data.close(); decompOut.close();
    }
}
