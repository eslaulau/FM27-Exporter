// Decompile the generic configuration accessors that feed FM27 expected-goals validation.
import java.io.File;
import java.io.PrintWriter;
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

public class TraceXGConfigAccessors extends GhidraScript {
    private static final long WINDOW=0x10000L;
    private Function ensure(long rva,String name,PrintWriter out) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            out.println("SKIP_NOT_EXEC\t"+name+"\t"+entry); return null;
        }
        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f==null) f=currentProgram.getFunctionManager().getFunctionContaining(entry);
        if(f!=null && f.getEntryPoint().equals(entry)) return f;
        Address end=entry.add(WINDOW);
        if(end.compareTo(block.getEnd())>0) end=block.getEnd();
        DisassembleCommand cmd=new DisassembleCommand(entry,new AddressSet(entry,end),true);
        cmd.applyTo(currentProgram,monitor);
        AddressSetView decoded=cmd.getDisassembledAddressSet();
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(decoded,true);
        while(it.hasNext()) { Instruction ins=it.next(); body.add(ins.getMinAddress(),ins.getMaxAddress()); }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            out.println("DECODE_TOO_SMALL\t"+name+"\t"+entry); return null;
        }
        return currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
    }

    private void decomp(long rva,String name,DecompInterface d,PrintWriter out) throws Exception {
        Function f=ensure(rva,name,out);
        if(f==null) return;
        out.println("\n// ===== "+f.getEntryPoint()+" "+name+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,55,monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }

    private void refs(long rva,String name,PrintWriter out) throws Exception {
        Address target=currentProgram.getImageBase().add(rva);
        out.println("\nREFERENCES_TO "+name+" RVA=0x"+Long.toHexString(rva));
        java.util.Iterator<Reference> refs=currentProgram.getReferenceManager().getReferencesTo(target);
        int n=0;
        while(refs.hasNext()) {
            Reference ref=refs.next();
            out.println(ref.getFromAddress()+" "+ref.getReferenceType()+" from-function="+
                currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress()));
            n++;
        }
        out.println("REFERENCE_COUNT="+n);
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-config-accessors-summary.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-config-accessors-decompilations.txt"),"UTF-8");
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);

        long[] seeds={
            0x128400L,0x3adecd0L,0x170a0L,0x15050L,
            0x12b6c0L,0x12bc10L,0x12ac30L,0x127410L,0x12b080L,
            0x12b400L,0x12b560L,0x12be60L,
            0x4997ec0L,0x4bfd4f0L,0x4bfd670L,0x4bfd3c0L
        };
        String[] names={
            "EXPECTED_GOALS_VALIDATOR","EXPECTED_GOALS_ROOT_SCHEMA_INITIALIZER",
            "WEIGHTED_XG_EVALUATOR","XG_FEATURE_BUILDER",
            "CONFIG_PATH_LOOKUP","CONFIG_VALUE_ITERATOR_SETUP","CONFIG_ENTRY_ACCESSOR",
            "CONFIG_NESTED_PROPERTY_GETTER","CONFIG_TYPED_VALUE_CONVERTER",
            "CONFIG_TYPED_VALUE_RETAIN_OR_COPY_A","CONFIG_TYPED_VALUE_RETAIN_OR_COPY_B",
            "CONFIG_TYPED_VALUE_CONTAINER_HELPER",
            "STATIC_LIFETIME_REGISTRATION_HELPER","XG_INSERT_SELECTOR_MAP",
            "XG_INSERT_COEFFICIENT_MAP","XG_INSERT_PARAMETER_MAP"
        };
        for(int i=0;i<seeds.length;i++) decomp(seeds[i],names[i],d,code);
        for(int i=0;i<seeds.length;i++) refs(seeds[i],names[i],summary);
        summary.println("\nNOTE=This script uses -noanalysis; references listed are only those materialized in this focused program, not a whole-module xref census.");
        d.dispose(); summary.close(); code.close();
    }
}
