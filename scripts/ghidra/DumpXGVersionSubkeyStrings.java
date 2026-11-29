// Dump static bytes and printable string content used to initialize XG version subkey handles.
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.mem.MemoryBlock;

public class DumpXGVersionSubkeyStrings extends GhidraScript {
    private void dump(long rva,String label,PrintWriter out) throws Exception {
        Address a=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(a);
        out.println("\n=== "+label+" RVA=0x"+Long.toHexString(rva).toUpperCase()+
            " VA="+a+" ===");
        if(block==null) {
            out.println("NO_MEMORY_BLOCK");
            return;
        }
        int size=(int)Math.min(0x60L,block.getEnd().subtract(a)+1);
        byte[] bytes=new byte[size];
        currentProgram.getMemory().getBytes(a,bytes);
        int nul=-1;
        for(int i=0;i<bytes.length;i++) if(bytes[i]==0) { nul=i; break; }
        int textLength=nul>=0?nul:bytes.length;
        out.println("UTF8="+new String(bytes,0,textLength,StandardCharsets.UTF_8));
        out.println("ASCII="+new String(bytes,0,textLength,StandardCharsets.US_ASCII));
        out.println("LENGTH_UNTIL_NUL="+(nul>=0?nul:"not-found-in-dump"));
        StringBuilder hex=new StringBuilder();
        for(int i=0;i<bytes.length;i++) {
            if(i%16==0) hex.append(String.format("\n%04X: ",i));
            hex.append(String.format("%02X ",bytes[i]&0xff));
        }
        out.println("HEX"+hex.toString());
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-dir");
        File dir=new File(args[0]); dir.mkdirs();
        PrintWriter out=new PrintWriter(new File(dir,"xg-version-subkey-strings.txt"),"UTF-8");
        dump(0x5090c08L,"VERSION_BYTE_KEY_0",out);
        dump(0x5090c15L,"VERSION_BYTE_KEY_1",out);
        dump(0x5090c25L,"VERSION_BYTE_KEY_2",out);
        dump(0x5090c33L,"VERSION_BYTE_KEY_3",out);
        out.close();
    }
}
