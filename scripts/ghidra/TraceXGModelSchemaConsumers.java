// Trace expected-goals schema key handles, descriptors, and provider consumers.
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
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

public class TraceXGModelSchemaConsumers extends GhidraScript {
    private static final long WINDOW=0x10000L;
    private final Set<Long> seen=new LinkedHashSet<>();

    private Function ensure(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NOT_EXEC\t"+name+"\t"+entry); return null;
        }
        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f==null) f=currentProgram.getFunctionManager().getFunctionContaining(entry);
        if(f!=null) { seen.add(f.getEntryPoint().subtract(currentProgram.getImageBase())); return f; }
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
        if(created!=null) seen.add(created.getEntryPoint().subtract(currentProgram.getImageBase()));
        return created;
    }

    private void dumpBlock(long rva,String name,int count,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        out.println("\nDATA "+name+" RVA=0x"+Long.toHexString(rva)+" VA="+a+" SIZE=0x"+Integer.toHexString(count));
        MemoryBlock b=currentProgram.getMemory().getBlock(a);
        if(b==null) { out.println("NO_MEMORY_BLOCK"); return; }
        byte[] bytes=new byte[count];
        try { currentProgram.getMemory().getBytes(a,bytes); }
        catch(Exception ex) { out.println("READ_ERROR "+ex.getMessage()); return; }
        StringBuilder hex=new StringBuilder();
        for(int i=0;i<bytes.length;i++) {
            if(i%16==0) hex.append(String.format("\n%04X: ",i));
            hex.append(String.format("%02X ",bytes[i]&0xff));
        }
        out.println("HEX"+hex.toString());
        int start=-1;
        for(int i=0;i<=bytes.length;i++) {
            boolean printable=i<bytes.length && bytes[i]>=0x20 && bytes[i]<=0x7e;
            if(printable && start<0) start=i;
            if(!printable && start>=0) {
                if(i-start>=3) out.println(String.format("ASCII +0x%04X: %s",start,
                    new String(bytes,start,i-start,StandardCharsets.US_ASCII)));
                start=-1;
            }
        }
    }

    private void decomp(Function f,String label,DecompInterface d,PrintWriter out) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,50,monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-schema-consumers-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(outDir,"xg-schema-consumers-data.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-schema-consumers-decompilations.txt"),"UTF-8");

        dumpBlock(0x50e0d20L,"COEFFICIENT_SCHEMA_DESCRIPTOR",0xC0,data);
        dumpBlock(0x4e1c088L,"COEFFICIENT_FIELD_KEY_B",0x60,data);
        dumpBlock(0x4c9d8d4L,"COEFFICIENT_FIELD_KEY_C",0x60,data);
        dumpBlock(0x4c9d8f5L,"COEFFICIENT_FIELD_KEY_H",0x50,data);
        dumpBlock(0x4f89993L,"COEFFICIENT_FIELD_KEY_I",0x50,data);
        dumpBlock(0x4e168baL,"COEFFICIENT_FIELD_KEY_J",0x50,data);
        dumpBlock(0x50e0fc0L,"PROVIDER_C_FIELD_KEY_TABLE",0x180,data);
        dumpBlock(0x4e9e3d2L,"PROVIDER_C_FIELD_KEY_A",0x50,data);
        dumpBlock(0x508252eL,"PROVIDER_C_FIELD_KEY_BLOCK",0x140,data);
        dumpBlock(0x50e0fd0L,"PROVIDER_C_FIELD_KEY_BLOCK_FOLLOWUP",0x130,data);

        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={
            0x128400L,0x3adecd0L,0x3adf110L,0x3585850L,0x35d1c80L,
            0x127550L,0x121520L,0x124f70L,0x120ac0L,
            0x14c480L,0xf8050L,0x338160L,0x41c460L,0xf93160L,
            0x455f450L,0x1877f0L,0x187ab0L,0x4bfb570L,
            0x1bc7b60L,0x1bc99b0L,0x1bcf620L
        };
        String[] names={
            "XG_MODEL_FEATURE_VALIDATOR","XG_ROOT_SCHEMA_REGISTRATION","XG_COEFFICIENT_SCHEMA_REGISTRATION",
            "XG_SCHEMA_KEY_INTERNER","XG_SCHEMA_DESCRIPTOR_REGISTRAR",
            "CONFIG_FIELD_DESCRIPTOR_BIND","CONFIG_SCHEMA_FINALIZER_A","CONFIG_SCHEMA_FINALIZER_B","PROVIDER_B_SETUP",
            "PROVIDER_D_RUNTIME_ENTRY","PROVIDER_A_RUNTIME_CONSUMER","PROVIDER_B_RUNTIME_CONSUMER_1",
            "PROVIDER_B_RUNTIME_CONSUMER_2","PROVIDER_B_RUNTIME_CONSUMER_3","PROVIDER_C_RUNTIME_CONSUMER",
            "PROVIDER_D_OBJECT_INITIALIZER","PROVIDER_E_OBJECT_INITIALIZER","PROVIDER_C_LARGE_SCHEMA_INITIALIZER",
            "PROVIDER_D_CONTAINER_HELPER_A","PROVIDER_D_CONTAINER_HELPER_B","PROVIDER_D_CONTAINER_HELPER_C"
        };
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],names[i],summary);
            if(f!=null) { decomp(f,names[i],d,code); count++; }
        }

        long[] targets={0x3585850L,0x35d1c80L,0x127550L,0x121520L,0x124f70L,0x14c480L};
        int callerCount=0;
        for(long target:targets) {
            Address a=currentProgram.getImageBase().add(target);
            java.util.Iterator<Reference> refs=currentProgram.getReferenceManager().getReferencesTo(a);
            while(refs.hasNext()) {
                Reference ref=refs.next();
                if(!ref.getReferenceType().isCall()) continue;
                Function caller=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                if(caller==null) continue;
                long rva=caller.getEntryPoint().subtract(currentProgram.getImageBase());
                if(seen.contains(rva)) continue;
                Function f=ensure(rva,"XG_SCHEMA_HELPER_CALLER_"+Long.toHexString(rva),summary);
                if(f!=null) { decomp(f,"DIRECT_CALLER_OF_SCHEMA_HELPER",d,code); callerCount++; }
            }
        }
        summary.println("DECOMPILED_FUNCTIONS="+count);
        summary.println("DIRECT_CALLER_FUNCTIONS="+callerCount);
        d.dispose(); summary.close(); data.close(); code.close();
    }
}
