// Focused follow-up: decode the 27 model registry rows and their parser/registrars.
import java.io.File;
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

public class TraceXGModelTables extends GhidraScript {
    private static final long WINDOW=0x10000L;
    private final Map<Long,Function> seen=new LinkedHashMap<>();

    private Function ensure(long rva,String name,PrintWriter out) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            out.println("SKIP_NOT_EXEC\t"+name+"\t"+entry); return null;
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
            out.println("DECODE_TOO_SMALL\t"+name+"\t"+entry); return null;
        }
        Function created=currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
        if(created!=null) seen.put(rva,created);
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
        for(int i=0;i+4<=bytes.length;i+=4) {
            int iv=bb.getInt(i);
            out.println(String.format("+0x%04X DWORD=0x%08X FLOAT=%g",i,iv,Float.intBitsToFloat(iv)));
        }
        StringBuilder ascii=new StringBuilder();
        int start=-1;
        for(int i=0;i<=bytes.length;i++) {
            boolean printable=i<bytes.length && (bytes[i]>=0x20 && bytes[i]<=0x7e);
            if(printable && start<0) start=i;
            if(!printable && start>=0) {
                if(i-start>=4) out.println(String.format("ASCII +0x%04X: %s",start,new String(bytes,start,i-start,"US-ASCII")));
                start=-1;
            }
        }
    }

    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x20000) return 55;
        if(n>0x8000) return 38;
        if(n>0x3000) return 26;
        return 24;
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
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-model-tables-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(outDir,"xg-model-tables-data.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-model-tables-decompilations.txt"),"UTF-8");

        // Each pair is 27 rows * 8 bytes. The first table supplies a model slot byte
        // and one DWORD; the second supplies the corresponding second DWORD.
        dumpBlock(0x50e0a00L,"MODEL_ROWS_A_27x8",0xD8,data);
        dumpBlock(0x50e0adcL,"MODEL_ROWS_B_27x8",0xD8,data);
        dumpBlock(0x50e0650L,"READY_CHECK_DESCRIPTOR_CONSTANTS",0x300,data);
        dumpBlock(0x4c5a969L,"FEATURE_SET_D_DESCRIPTOR",0x80,data);
        dumpBlock(0x587e3e8L,"XG_MODEL_REGISTRY_GLOBAL",0x50,data);
        dumpBlock(0x4e18a18L,"XG_MODEL_REGISTRY_VTABLE",0x80,data);

        long[] seeds={
            0x4bf9ae0L,0x4bf9b80L,0x4bf9590L,0x4bf94c0L,
            0x4bf98f0L,0x4bf9650L,0x4bfb570L,0x1877f0L,
            0x187ab0L,0x4bf9740L,0x121a60L
        };
        String[] names={
            "XG_MODEL_27_ROW_LOOP","XG_MODEL_ROW_PARSER","XG_REGISTRY_READY_CHECK",
            "XG_REGISTRY_SINGLETON_INITIALIZER","XG_REGISTER_FEATURE_SET_A_HELPER",
            "XG_REGISTER_FEATURE_SET_B_HELPER","XG_REGISTER_FEATURE_SET_C_HELPER",
            "XG_REGISTER_FEATURE_SET_D_RESOURCE_HELPER","XG_REGISTER_FEATURE_SET_E_RESOURCE_HELPER",
            "XG_REGISTER_FINALIZER_HELPER","MODEL_RESOURCE_ID_LOADER"
        };
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        int count=0;
        for(int i=0;i<seeds.length;i++) {
            Function f=ensure(seeds[i],names[i],summary);
            if(f!=null) { decomp(f,names[i],d,code); count++; }
        }

        // Record every direct native CALL reference to the parser/registration functions.
        long[] targets={0x4bf9ae0L,0x4bf9b80L,0x4bf98f0L,0x4bf9650L,0x4bfb570L,
                        0x1877f0L,0x187ab0L,0x4bf9740L,0x121a60L};
        for(long target:targets) {
            Address a=currentProgram.getImageBase().add(target);
            java.util.Iterator<Reference> refs=currentProgram.getReferenceManager().getReferencesTo(a);
            summary.println("\nCALLERS_OF_RVA_0x"+Long.toHexString(target));
            int n=0;
            while(refs.hasNext()) {
                Reference r=refs.next();
                if(!r.getReferenceType().isCall()) continue;
                summary.println(r.getFromAddress()+" -> "+r.getToAddress()+" TYPE="+r.getReferenceType());
                if(++n>=100) break;
            }
            summary.println("CALLER_COUNT_LISTED="+n);
        }
        summary.println("\nDECOMPILED_FUNCTIONS="+count);
        summary.println("NOTE=Static bytes are from the packaged native DLL image, not live process memory.");
        d.dispose(); summary.close(); data.close(); code.close();
    }
}
