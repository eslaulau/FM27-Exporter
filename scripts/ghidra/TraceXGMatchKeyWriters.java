// Trace all known MATCH+0xA3A writers and expected-goals model version key fields.
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.Reference;

public class TraceXGMatchKeyWriters extends GhidraScript {
    private Function getFunction(long rva,String name,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        Function f=currentProgram.getFunctionManager().getFunctionAt(a);
        if(f==null) f=currentProgram.getFunctionManager().getFunctionContaining(a);
        if(f==null) {
            out.println("NO_FUNCTION "+name+" "+a);
            return null;
        }
        out.println("FUNCTION "+name+" ENTRY="+f.getEntryPoint()+" BODY_BYTES="+f.getBody().getNumAddresses());
        return f;
    }
    private void dump(long rva,String name,int size,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        out.println("\nDATA "+name+" RVA=0x"+Long.toHexString(rva)+" VA="+a+" SIZE=0x"+Integer.toHexString(size));
        MemoryBlock b=currentProgram.getMemory().getBlock(a);
        if(b==null) { out.println("NO_MEMORY_BLOCK"); return; }
        byte[] bytes=new byte[size];
        try { currentProgram.getMemory().getBytes(a,bytes); }
        catch(Exception e) { out.println("READ_ERROR "+e.getMessage()); return; }
        int start=-1;
        for(int i=0;i<=bytes.length;i++) {
            boolean printable=i<bytes.length && bytes[i]>=0x20 && bytes[i]<=0x7e;
            if(printable && start<0) start=i;
            if(!printable && start>=0) {
                if(i-start>=2) out.println(String.format("ASCII +0x%04X: %s",start,
                    new String(bytes,start,i-start,StandardCharsets.US_ASCII)));
                start=-1;
            }
        }
        StringBuilder hex=new StringBuilder();
        for(int i=0;i<bytes.length;i++) {
            if(i%16==0) hex.append(String.format("\n%04X: ",i));
            hex.append(String.format("%02X ",bytes[i]&0xff));
        }
        out.println("HEX"+hex);
    }
    private void refs(long rva,String label,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        out.println("\nREFERENCES_TO "+label+" "+a);
        java.util.Iterator<Reference> it=currentProgram.getReferenceManager().getReferencesTo(a);
        int n=0;
        while(it.hasNext()) {
            Reference r=it.next();
            Function owner=currentProgram.getFunctionManager().getFunctionContaining(r.getFromAddress());
            out.println("FROM="+r.getFromAddress()+" TYPE="+r.getReferenceType()+" OWNER="+(owner==null?"none":owner.getEntryPoint()));
            n++;
        }
        out.println("COUNT="+n);
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File dir=new File(args[0]); dir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(dir,"xg-match-key-writers-summary.txt"),"UTF-8");
        PrintWriter data=new PrintWriter(new File(dir,"xg-match-key-version-string-dump.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(dir,"xg-match-key-writers-decompilations.txt"),"UTF-8");
        long[] globals={0x588FA38L,0x588FA40L,0x588FA48L,0x588FA50L,0x588E378L,0x588EBE8L};
        String[] labels={"VERSION_BYTE_KEY_0","VERSION_BYTE_KEY_1","VERSION_BYTE_KEY_2","VERSION_BYTE_KEY_3","MODEL_CONFIG_KEY_A","MODEL_CONFIG_KEY_B"};
        for(int i=0;i<globals.length;i++) dump(globals[i],labels[i],0x60,data);

        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        long[] seeds={0x28D3D80L,0x32240A0L,0x4C28970L,0x12B080L,0x128400L,0x15050L,0x170A0L};
        String[] names={"MATCH_MODEL_KEY_DYNAMIC_WRITER","MATCH_MODEL_KEY_INIT_WRITER_A",
            "MATCH_MODEL_KEY_INIT_WRITER_B","XG_VERSION_NUMBER_TO_4BYTE_KEY",
            "EXPECTED_GOALS_VALIDATOR","XG_FEATURE_BUILDER","XG_WEIGHTED_EVALUATOR"};
        for(int i=0;i<seeds.length;i++) {
            Function f=getFunction(seeds[i],names[i],summary);
            if(f!=null) {
                code.println("\n// ===== "+f.getEntryPoint()+" "+names[i]+" =====");
                DecompileResults r=d.decompileFunction(f,55,monitor);
                if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
                    code.println(r.getDecompiledFunction().getC());
                else code.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
            }
        }
        refs(0x28D3D80L,"DYNAMIC_KEY_WRITER",summary);
        refs(0x32240A0L,"KEY_INIT_WRITER_A",summary);
        refs(0x4C28970L,"KEY_INIT_WRITER_B",summary);
        d.dispose(); summary.close(); data.close(); code.close();
    }
}
