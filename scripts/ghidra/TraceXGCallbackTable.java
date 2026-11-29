// Dump the static callback table which contains a DATA reference to XG validator 0x180128400.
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

public class TraceXGCallbackTable extends GhidraScript {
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
        while(it.hasNext()) { Instruction ins=it.next(); body.add(ins.getMinAddress(),ins.getMaxAddress()); }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            summary.println("DECODE_TOO_SMALL\t"+name+"\t"+entry); return null;
        }
        Function created=currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
        if(created!=null) seen.add(created.getEntryPoint().subtract(currentProgram.getImageBase()));
        return created;
    }

    private void dump(long rva,String name,int count,PrintWriter out) throws Exception {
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
        out.println("HEX"+hex);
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
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null) out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-callback-table-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(outDir,"xg-callback-table-data.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-callback-table-decompilations.txt"),"UTF-8");

        dump(0x18178280L,"CALLBACK_POINTER_TABLE_AROUND_VALIDATOR_REF",0x300,data);
        dump(0x3adec90L,"ROOT_SCHEMA_STATIC_CALLBACK_ADJACENT_CODE",0x100,data);
        dump(0x1283e0L,"EXPECTED_GOALS_VALIDATOR_ENTRY_CONTEXT",0x100,data);
        dump(0x50e0640L,"XG_CATEGORY_FEATURE_NAME_STRINGS",0x220,data);
        dump(0x587e3e8L,"LIVE_XG_REGISTRY_OBJECT_STORAGE",0x50,data);

        long target=0x128400L;
        java.util.Iterator<Reference> refs=currentProgram.getReferenceManager().getReferencesTo(
            currentProgram.getImageBase().add(target));
        summary.println("REFERENCES_TO_XG_VALIDATOR");
        while(refs.hasNext()) {
            Reference ref=refs.next();
            summary.println("FROM="+ref.getFromAddress()+" RVA=0x"+Long.toHexString(ref.getFromAddress().subtract(currentProgram.getImageBase()))+
                " TYPE="+ref.getReferenceType()+" OPERAND="+ref.getOperandIndex());
            for(int delta=-0x40;delta<=0x40;delta+=8) {
                Address q=ref.getFromAddress().add(delta);
                try {
                    long value=currentProgram.getMemory().getLong(q);
                    if(value>=currentProgram.getImageBase().getOffset() &&
                       value<currentProgram.getImageBase().getOffset()+0x80000000L)
                        summary.println("NEAR_QWORD "+q+" RVA=0x"+Long.toHexString(q.subtract(currentProgram.getImageBase()))+
                            " -> VA=0x"+Long.toHexString(value)+" targetRVA=0x"+Long.toHexString(value-currentProgram.getImageBase().getOffset()));
                } catch(Exception ignored) {}
            }
        }

        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={0x128400L,0x3adec90L,0x3adecd0L,0x4997ec0L,0x170a0L,0x15050L,0x4bfd4f0L,0x4bfd670L,0x4bfd3c0L};
        String[] names={"EXPECTED_GOALS_VALIDATOR","ROOT_SCHEMA_ADJACENT_STATIC_HELPER","EXPECTED_GOALS_ROOT_REGISTRATION",
            "SCHEMA_DESCRIPTOR_REGISTRAR","WEIGHTED_XG_EVALUATOR","XG_FEATURE_BUILDER","XG_REGISTRY_INSERT_A","XG_REGISTRY_INSERT_B","XG_REGISTRY_INSERT_C"};
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],names[i],summary);
            if(f!=null) { decomp(f,names[i],d,code); count++; }
        }
        summary.println("DECOMPILED_FUNCTIONS="+count);
        d.dispose(); summary.close(); data.close(); code.close();
    }
}
