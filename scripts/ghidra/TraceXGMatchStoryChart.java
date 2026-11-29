// Trace FM27's managed XG match-story chart binding and data extraction path.
import java.io.File;
import java.io.PrintWriter;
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

public class TraceXGMatchStoryChart extends GhidraScript {
    private static final long WINDOW=0x10000L;
    private static final int MAX_CALLERS=32;
    private static final int MAX_CALLEES=36;
    private final Map<Long,Function> seen=new LinkedHashMap<>();
    private final Map<Long,String> seeds=new LinkedHashMap<>();
    {
        seeds.put(0x97e1d0L,"XG_CHART_BIND_DATASET");
        seeds.put(0x980450L,"XG_CHART_UNBIND_DATASET");
        seeds.put(0x97f850L,"XG_CHART_ON_DATA_VALUE_CHANGED");
        seeds.put(0x97f060L,"XG_CHART_EXTRACT_GRAPH_POINTS_FROM_RECORD_LIST");
        seeds.put(0x971270L,"XG_CHART_DATAPOINT_CONSTRUCTOR");
        seeds.put(0x980a00L,"XG_CHART_HOME_DATA_GETTER");
        seeds.put(0x978ce0L,"XG_CHART_AWAY_DATA_GETTER");
        seeds.put(0x9736b0L,"XG_CHART_XG_BINDING_PATH_GETTER");
        seeds.put(0x980a50L,"XG_CHART_XG_BINDING_PATH_SETTER");
        seeds.put(0x973670L,"XG_CHART_DATAPOINT_BINDING_NAME_GETTER");
        seeds.put(0x973750L,"XG_CHART_DATAPOINT_BINDING_NAME_SETTER");
        seeds.put(0x980790L,"XG_CHART_CONSTRUCTOR");
        seeds.put(0x984b00L,"XG_CHART_UXML_CREATE_INSTANCE");
        seeds.put(0x9850e0L,"XG_CHART_UXML_DESERIALIZE");
        seeds.put(0x97ea30L,"XG_CHART_CONFIGURE_DATAPOINT_VISUALS");
        seeds.put(0x980180L,"XG_CHART_SET_SCORE_POINT_VISUALS");
        seeds.put(0x97ef70L,"XG_CHART_DRAW_CONTENT");
        seeds.put(0x97fee0L,"XG_CHART_PLOT_DATASET_VALUES");
    }
    private Function ensure(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NOT_EXECUTABLE\t"+name+"\t"+entry); return null;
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
            summary.println("DECODE_TOO_SMALL\t"+name+"\t"+entry+"\t"+cmd.getStatusMsg()); return null;
        }
        Function created=currentProgram.getFunctionManager().createFunction(name,entry,body,
            ghidra.program.model.symbol.SourceType.ANALYSIS);
        if(created!=null) seen.put(rva,created);
        return created;
    }
    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x18000L) return 45;
        if(n>0x6000L) return 30;
        if(n>0x2000L) return 22;
        return 15;
    }
    private Set<Long> callees(Function f,PrintWriter refs) {
        Set<Long> result=new LinkedHashSet<>();
        InstructionIterator it=currentProgram.getListing().getInstructions(f.getBody(),true);
        while(it.hasNext()) {
            Instruction ins=it.next();
            for(Reference ref:currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                if(!ref.getReferenceType().isCall()) continue;
                long rva;
                try { rva=ref.getToAddress().subtract(currentProgram.getImageBase()); }
                catch(Exception ex) { continue; }
                refs.println("CALL\tFROM=0x"+Long.toHexString(ins.getAddress().subtract(currentProgram.getImageBase()))+
                    "\tTO=0x"+Long.toHexString(rva)+"\tPARENT="+f.getEntryPoint());
                if(rva>=0 && rva<=0xffffffffL) result.add(rva);
            }
        }
        return result;
    }
    private void dec(Function f,String label,DecompInterface d,PrintWriter out) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        DecompileResults r=d.decompileFunction(f,timeout(f),monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"null":r.getErrorMessage()));
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<1) throw new IllegalArgumentException("args: output-directory");
        File outDir=new File(args[0]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"xg-chart-summary.txt"),"UTF-8");
        PrintWriter refs=new PrintWriter(new File(outDir,"xg-chart-xrefs.txt"),"UTF-8");
        PrintWriter body=new PrintWriter(new File(outDir,"xg-chart-decompilations.txt"),"UTF-8");
        DecompInterface d=new DecompInterface();
        d.toggleCCode(true); d.toggleSyntaxTree(true); d.setSimplificationStyle("decompile");
        d.openProgram(currentProgram);
        Map<Long,Function> seedFunctions=new LinkedHashMap<>();
        Set<Long> callers=new LinkedHashSet<>(),directCallees=new LinkedHashSet<>();
        for(Map.Entry<Long,String> e:seeds.entrySet()) {
            Function f=ensure(e.getKey(),e.getValue(),summary);
            if(f==null) continue;
            seedFunctions.put(e.getKey(),f);
            dec(f,e.getValue(),d,body);
            directCallees.addAll(callees(f,refs));
            Address target=f.getEntryPoint();
            java.util.Iterator<Reference> it=currentProgram.getReferenceManager().getReferencesTo(target);
            while(it.hasNext()) {
                Reference ref=it.next();
                if(!ref.getReferenceType().isCall()) continue;
                Function caller=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                if(caller!=null) callers.add(caller.getEntryPoint().subtract(currentProgram.getImageBase()));
            }
        }
        int n=0;
        for(long r:callers) {
            if(n++>=MAX_CALLERS) break;
            if(seedFunctions.containsKey(r)) continue;
            Function f=ensure(r,"XG_CHART_CALLER_"+Long.toHexString(r),summary);
            if(f!=null) dec(f,"INCOMING_CALLER",d,body);
        }
        n=0;
        for(long r:directCallees) {
            if(n++>=MAX_CALLEES) break;
            if(seedFunctions.containsKey(r)||callers.contains(r)) continue;
            Function f=ensure(r,"XG_CHART_CALLEE_"+Long.toHexString(r),summary);
            if(f!=null) dec(f,"DIRECT_CALLEE",d,body);
        }
        summary.println("SEEDS="+seedFunctions.size());
        summary.println("INCOMING_CALLERS="+callers.size());
        summary.println("DIRECT_CALLEES="+directCallees.size());
        d.dispose(); summary.close(); refs.close(); body.close();
    }
}
