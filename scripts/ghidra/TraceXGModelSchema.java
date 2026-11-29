// Focused Ghidra trace of the native expected-goals model schema parser and validator.
import java.io.File;
import java.io.PrintWriter;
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

public class TraceXGModelSchema extends GhidraScript {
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

    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x20000) return 60;
        if(n>0x8000) return 40;
        if(n>0x3000) return 28;
        return 25;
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
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-model-schema-summary.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-model-schema-decompilations.txt"),"UTF-8");
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);

        long[] seeds={
            0x128400L,0x3adecd0L,0x3adf110L,
            0x4bf9590L,0x4bf94c0L,0x4bf9df0L,0x4bf9ae0L,0x4bf9b80L,
            0x180121a60L,0x4bf98f0L,0x4bf9650L,0x4bfb570L,
            0x1801877f0L,0x180187ab0L,0x4bf9740L
        };
        String[] names={
            "XG_SCHEMA_MODEL_AND_FEATURE_VALIDATOR",
            "XG_EXPECTED_GOALS_SCHEMA_ROOT_PARSER",
            "XG_COEFFICIENT_SCHEMA_FIELD_PARSER",
            "XG_REGISTRY_READY_CHECK",
            "XG_REGISTRY_SINGLETON_INITIALIZER",
            "XG_27_SLOT_CONFIG_OBJECT_CONSTRUCTOR",
            "XG_27_SLOT_CONFIG_TABLE_WRITER",
            "XG_27_SLOT_CONFIG_ROW_COPY_HELPER",
            "REGISTRY_INIT_SEQUENCE_HELPER_UNCLASSIFIED",
            "XG_PROVIDER_A_INITIALIZER",
            "XG_PROVIDER_B_INITIALIZER",
            "XG_PROVIDER_C_INITIALIZER",
            "XG_PROVIDER_D_RESOURCE_HELPER",
            "XG_PROVIDER_E_RESOURCE_HELPER",
            "XG_REGISTRY_FINALIZER_INITIALIZER"
        };
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],names[i],summary);
            if(f!=null) { decomp(f,names[i],d,code); count++; }
        }

        // Direct CALL callers of the schema parser and validation entries.
        long[] targets={0x128400L,0x3adecd0L,0x3adf110L,0x4bf9590L,0x180121a60L};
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
                Function f=ensure(rva,"XG_SCHEMA_DIRECT_CALLER_"+Long.toHexString(rva),summary);
                if(f!=null) { decomp(f,"DIRECT_CALLER_OF_SCHEMA_OR_REGISTRY_ENTRY",d,code); callerCount++; }
            }
        }
        summary.println("DECOMPILED_FUNCTIONS="+count);
        summary.println("DIRECT_CALLER_FUNCTIONS="+callerCount);
        d.dispose(); summary.close(); code.close();
    }
}
