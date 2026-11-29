// Trace the config manager/provider path used to resolve expected_goals/models.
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
import ghidra.program.model.symbol.SourceType;

public class TraceXGConfigProvider extends GhidraScript {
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
        while(it.hasNext()) {
            Instruction ins=it.next();
            body.add(ins.getMinAddress(),ins.getMaxAddress());
        }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            out.println("DECODE_TOO_SMALL\t"+name+"\t"+entry); return null;
        }
        try {
            return currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS);
        } catch(Exception ex) {
            out.println("CREATE_FUNCTION_ERROR\t"+name+"\t"+ex.getMessage());
            return currentProgram.getFunctionManager().getFunctionAt(entry);
        }
    }
    private void decomp(long rva,String name,DecompInterface d,PrintWriter out) throws Exception {
        Function f=ensure(rva,name,out);
        if(f==null) return;
        out.println("\n// ===== "+f.getEntryPoint()+" "+name+" =====");
        DecompileResults r=d.decompileFunction(f,75,monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File dir=new File(args[0]); dir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(dir,"xg-config-provider-summary.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(dir,"xg-config-provider-decompilations.txt"),"UTF-8");
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={
            0x12b6c0L,0x12bc10L,0x12ac30L,0x127410L,
            0xe35ab0L,0x14836a0L,0xe3a4b0L,0x3acaab0L,
            0x12ae10L,0x12af30L,0x12ae20L,0x12b400L,0x12b560L,0x12be60L,
            0x3585850L,0x4bfb570L
        };
        String[] names={
            "XG_CONFIG_PATH_LOOKUP_WRAPPER","XG_CONFIG_ITERATOR_SETUP",
            "XG_CONFIG_ENTRY_ACCESSOR","XG_CONFIG_NESTED_PROPERTY_LOOKUP",
            "CONFIG_ROOT_SINGLETON_ACCESSOR","CONFIG_PATH_RESOLVER",
            "CONFIG_ITERATOR_PROVIDER_LOOKUP","CONFIG_ITERATOR_OBJECT_INITIALIZER",
            "CONFIG_ENTRY_MAP_LOOKUP","CONFIG_ENTRY_VALUE_EXTRACTOR",
            "CONFIG_ENTRY_LIFETIME_HELPER","CONFIG_TYPED_VALUE_RETAIN_A",
            "CONFIG_TYPED_VALUE_RETAIN_B","CONFIG_TYPED_CONTAINER_HELPER",
            "STRING_KEY_INTERNER","MATCH_STAT_PROVIDER_SCHEMA"
        };
        for(int i=0;i<seeds.length;i++) {
            summary.println("SEED\t"+names[i]+"\tRVA=0x"+Long.toHexString(seeds[i]));
            decomp(seeds[i],names[i],d,code);
        }
        d.dispose(); summary.close(); code.close();
    }
}
