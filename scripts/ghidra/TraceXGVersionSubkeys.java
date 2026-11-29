// Trace initialization and use of the four expected-goals version subkey handles.
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;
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

public class TraceXGVersionSubkeys extends GhidraScript {
    private static class RefRow {
        String from, target, label, kind, owner, end, instruction;
    }
    private long parseHex(String s) {
        String v=s.trim();
        if(v.startsWith("0x") || v.startsWith("0X")) v=v.substring(2);
        return Long.parseUnsignedLong(v,16);
    }
    private Function ensureFunction(long beginRva,long endRva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(beginRva);
        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f!=null && f.getBody().getNumAddresses()>1) return f;
        if(f!=null) {
            try { currentProgram.getFunctionManager().removeFunction(entry); }
            catch(Exception ignored) {}
        }
        Address end=currentProgram.getImageBase().add(endRva-1);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NOT_EXEC\t"+name+"\t"+entry);
            return null;
        }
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
            summary.println("DISASSEMBLY_TOO_SMALL\t"+name+"\t"+entry+"\t"+body.getNumAddresses());
            return currentProgram.getFunctionManager().getFunctionAt(entry);
        }
        try {
            f=currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS);
        } catch(Exception ex) {
            summary.println("CREATE_FUNCTION_ERROR\t"+name+"\t"+entry+"\t"+ex.getMessage());
            f=currentProgram.getFunctionManager().getFunctionAt(entry);
        }
        return f;
    }
    private void dumpFunction(long beginRva,long endRva,String name,DecompInterface decomp,
                              PrintWriter summary,PrintWriter code) throws Exception {
        Function f=ensureFunction(beginRva,endRva,name,summary);
        if(f==null) return;
        summary.println("FUNCTION\t"+name+"\tENTRY="+f.getEntryPoint()+"\tBODY_BYTES="+f.getBody().getNumAddresses());
        code.println("\n// ===== "+name+" ENTRY="+f.getEntryPoint()+" =====");
        DecompileResults r=decomp.decompileFunction(f,60,monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            code.println(r.getDecompiledFunction().getC());
        else code.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<2) throw new IllegalArgumentException("args: xref-tsv output-dir");
        File tsv=new File(args[0]);
        File outDir=new File(args[1]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-version-subkeys-summary.txt"),"UTF-8");
        PrintWriter code=new PrintWriter(new File(outDir,"xg-version-subkeys-decompilations.txt"),"UTF-8");
        PrintWriter refs=new PrintWriter(new File(outDir,"xg-version-subkeys-xrefs.txt"),"UTF-8");
        Map<Long,Long> ranges=new LinkedHashMap<>();
        Map<Long,String> labels=new LinkedHashMap<>();
        Map<Long,Integer> counts=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new FileReader(tsv))) {
            String line=in.readLine();
            while((line=in.readLine())!=null) {
                String[] c=line.split("\t",10);
                if(c.length<10) continue;
                long begin=parseHex(c[7]), end=parseHex(c[8]);
                ranges.put(begin,end);
                labels.put(begin,c[2]);
                counts.put(begin,counts.getOrDefault(begin,0)+1);
                refs.println("FROM_RVA="+c[0]+"\tTARGET_RVA="+c[1]+"\tLABEL="+c[2]+"\tKIND="+c[3]+
                    "\tOWNER="+c[7]+"\tINSTRUCTION="+c[9]);
            }
        }
        summary.println("UNIQUE_XREF_OWNER_FUNCTIONS="+ranges.size());
        for(Map.Entry<Long,Long> e:ranges.entrySet()) {
            long begin=e.getKey(), end=e.getValue();
            String name="XG_VERSION_HANDLE_XREF_"+Long.toHexString(begin).toUpperCase();
            summary.println("XREF_OWNER\t"+name+"\tRVA=0x"+Long.toHexString(begin).toUpperCase()+
                "\tLABEL="+labels.get(begin)+"\tREFS="+counts.get(begin));
        }
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        int done=0;
        for(Map.Entry<Long,Long> e:ranges.entrySet()) {
            String name="XG_VERSION_HANDLE_XREF_"+Long.toHexString(e.getKey()).toUpperCase();
            dumpFunction(e.getKey(),e.getValue(),name,d,summary,code);
            done++;
        }
        long[] seeds={0x127410L,0x12B080L,0x128400L,0x3ADECD0L,0x3585850L};
        String[] seedNames={"NESTED_PROPERTY_LOOKUP","VERSION_KEY_CONVERTER",
            "EXPECTED_GOALS_VALIDATOR","EXPECTED_GOALS_ROOT_SCHEMA_REGISTER",
            "STRING_KEY_INTERNER"};
        for(int i=0;i<seeds.length;i++) {
            Address a=currentProgram.getImageBase().add(seeds[i]);
            Function f=currentProgram.getFunctionManager().getFunctionAt(a);
            if(f==null) f=currentProgram.getFunctionManager().getFunctionContaining(a);
            if(f!=null) {
                summary.println("SEED\t"+seedNames[i]+"\tENTRY="+f.getEntryPoint()+
                    "\tBODY_BYTES="+f.getBody().getNumAddresses());
                code.println("\n// ===== "+seedNames[i]+" ENTRY="+f.getEntryPoint()+" =====");
                DecompileResults r=d.decompileFunction(f,60,monitor);
                if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
                    code.println(r.getDecompiledFunction().getC());
                else code.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
            } else summary.println("SEED_NO_FUNCTION\t"+seedNames[i]+"\t"+a);
        }
        summary.println("DECOMPILED_XREF_OWNERS="+done);
        d.dispose(); summary.close(); code.close(); refs.close();
    }
}
