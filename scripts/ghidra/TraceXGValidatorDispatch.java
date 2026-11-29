// Trace the actual callback/descriptor dispatch for FM27 expected_goals/models.
import java.io.File;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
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

public class TraceXGValidatorDispatch extends GhidraScript {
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
        ByteBuffer bb=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i+8<=bytes.length;i+=8) {
            long q=bb.getLong(i);
            if(q>=currentProgram.getImageBase().getOffset() &&
               q<currentProgram.getImageBase().getOffset()+0x80000000L) {
                out.println(String.format("PTR +0x%04X VA=0x%016X RVA=0x%X",i,q,q-currentProgram.getImageBase().getOffset()));
            }
        }
        int start=-1;
        for(int i=0;i<=bytes.length;i++) {
            boolean printable=i<bytes.length && bytes[i]>=0x20 && bytes[i]<=0x7e;
            if(printable && start<0) start=i;
            if(!printable && start>=0) {
                if(i-start>=3) out.println(String.format("ASCII +0x%04X: %s",start,new String(bytes,start,i-start,"US-ASCII")));
                start=-1;
            }
        }
    }

    private void decomp(Function f,String label,DecompInterface d,PrintWriter out) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,55,monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }

    private void refs(long rva,String label,PrintWriter out) throws Exception {
        Address target=currentProgram.getImageBase().add(rva);
        out.println("\nREFERENCES_TO "+label+" RVA=0x"+Long.toHexString(rva)+" VA="+target);
        java.util.Iterator<Reference> it=currentProgram.getReferenceManager().getReferencesTo(target);
        int n=0;
        while(it.hasNext()) {
            Reference r=it.next();
            Function owner=currentProgram.getFunctionManager().getFunctionContaining(r.getFromAddress());
            long ownerRva=owner==null?-1:owner.getEntryPoint().subtract(currentProgram.getImageBase());
            out.println("FROM="+r.getFromAddress()+" FROM_RVA=0x"+Long.toHexString(r.getFromAddress().subtract(currentProgram.getImageBase()))+
                " TYPE="+r.getReferenceType()+" SOURCE_FUNC_RVA="+(ownerRva<0?"none":"0x"+Long.toHexString(ownerRva)));
            n++;
        }
        out.println("REFERENCE_COUNT="+n);
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-validator-dispatch-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(outDir,"xg-validator-descriptor-dump.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-validator-dispatch-decompilations.txt"),"UTF-8");

        dumpBlock(0x3adec90L,"EXPECTED_GOALS_ROOT_SCHEMA_DESCRIPTOR",0x100,data);
        dumpBlock(0x50e0730L,"EXPECTED_GOALS_MODELS_PATH_STRING",0x60,data);
        dumpBlock(0x50e0650L,"MODEL_CATEGORY_AND_FEATURE_DESCRIPTOR_STRINGS",0x200,data);
        dumpBlock(0x50e06d0L,"FEATURE_NAME_DESCRIPTOR_BLOCK",0x100,data);
        dumpBlock(0x5890d70L,"ROOT_SCHEMA_PATH_GLOBAL",0x40,data);
        dumpBlock(0x587e3e8L,"LIVE_XG_REGISTRY_GLOBAL",0x50,data);

        refs(0x128400L,"EXPECTED_GOALS_VALIDATOR",summary);
        refs(0x3adec90L,"ROOT_SCHEMA_DESCRIPTOR",summary);
        refs(0x128400L-0x10,"NEAR_VALIDATOR_ENTRY_MINUS_10",summary);

        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={
            0x128400L,0x3adecd0L,0x4997ec0L,0x122b00L,
            0x170a0L,0x15050L,0x4bfd4f0L,0x4bfd670L,0x4bfd3c0L,
            0x4bf94c0L,0x4bf9590L
        };
        String[] names={
            "EXPECTED_GOALS_VALIDATOR","EXPECTED_GOALS_ROOT_SCHEMA_REGISTRATION",
            "SCHEMA_DESCRIPTOR_DISPATCH_REGISTRAR","PLAYER_RATING_ROLE_SCHEMA_CONSUMER",
            "WEIGHTED_XG_EVALUATOR","XG_FEATURE_BUILDER",
            "XG_REGISTRY_INSERT_HELPER_A","XG_REGISTRY_INSERT_HELPER_B","XG_REGISTRY_INSERT_HELPER_C",
            "XG_REGISTRY_INITIALIZER","XG_REGISTRY_READY_CHECK"
        };
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],names[i],summary);
            if(f!=null) { decomp(f,names[i],d,code); count++; }
        }
        summary.println("\nDECOMPILED_FUNCTIONS="+count);
        d.dispose(); summary.close(); data.close(); code.close();
    }
}
