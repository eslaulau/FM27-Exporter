// Decompile exact native target seeds using the PE Exception Directory (.pdata).
// Focused on the shared candidate acceptance/output helper.
import java.io.*;
import java.util.*;
import ghidra.app.cmd.disassemble.DisassembleCommand;
import ghidra.app.decompiler.*;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.*;
import ghidra.program.model.listing.*;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.*;

public class DecompileNativeTargetSeeds extends GhidraScript {
    private static final long EXCEPTION_RVA=0x18176000L;
    private static final long EXCEPTION_SIZE=0x1A8710L;
    private final NavigableMap<Long,long[]> ranges=new TreeMap<>();
    private final LinkedHashMap<Long,String> seeds=new LinkedHashMap<>();

    {
                seeds.put(0x48ACFD0L,"SHARED_CANDIDATE_SAMPLE_RESOLVER_AND_OUTPUT_HELPER");
        seeds.put(0x48ADC70L,"CANDIDATE_OUTPUT_RECORD_BUILDER");
        seeds.put(0x494AA30L,"TIME_INDEXED_CANDIDATE_INDEX_RESOLVER");
        seeds.put(0x98CE50L,"HISTORY_SAMPLE_VALIDITY_GATE");
        seeds.put(0x98C940L,"HISTORY_SAMPLE_INDEX_RESOLVER");
        seeds.put(0x47BA760L,"PLAYER_HISTORY_SAMPLE_ADVANCE");
        seeds.put(0x103A10L,"IP_ROLE_DUTY_COMPACT_ID_WRITER");
        seeds.put(0x2B05590L,"MATCH_PLAYER_TACTIC_STATE_COPY");
        seeds.put(0x3AD90L,"PLAYER_SPATIAL_CONTEXT_PARAMETER_BUILDER");
        seeds.put(0x3BAF0L,"PLAYER_SPATIAL_CONTEXT_PARAMETER_SMOOTHER");
        seeds.put(0x104760L,"IP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        seeds.put(0x1043B0L,"OOP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        seeds.put(0x42F6660L,"PLAYER_TACTIC_SNAPSHOT_REFRESH_CALLER_A");
        seeds.put(0x42F72A0L,"PLAYER_TACTIC_SNAPSHOT_REFRESH_CALLER_B");
        seeds.put(0x49812D0L,"PLAYER_TACTIC_SNAPSHOT_REFRESH_CALLER_C");
        seeds.put(0x72B20L,"PLAYER_SLOT_PHASE_TACTIC_REFRESH");
        seeds.put(0xF8050L,"MATCH_PLAYER_INSTANCE_INITIALIZATION");
    }

    private void loadRanges() throws Exception {
        Address table=currentProgram.getImageBase().add(EXCEPTION_RVA);
        for(long i=0;i<EXCEPTION_SIZE/12;i++) {
            Address row=table.add(i*12);
            long b=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row));
            long e=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row.add(4)));
            long u=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row.add(8)));
            if(b<e && e<=currentProgram.getMaxAddress().subtract(currentProgram.getImageBase())+1)
                ranges.put(b,new long[]{e,u});
        }
    }


    // Some native x64 leaf routines have direct CALL targets but no separate
    // RUNTIME_FUNCTION row in the PE Exception Directory. Decode from the exact
    // executable entry until RET/IRET, within a bounded window. This intentionally
    // does not stop on an internal JMP: switch lowering may contain computed jumps.
    private Function ensureExecutableLeafWithoutPdata(long start,String name,PrintWriter summary) throws Exception {
        Address base=currentProgram.getImageBase();
        Address entry=base.add(start);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("NO_PDATA_NOT_EXECUTABLE\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        Function containing=currentProgram.getFunctionManager().getFunctionContaining(entry);
        if(containing!=null && containing.getEntryPoint().equals(entry) &&
            containing.getBody().getNumAddresses()>1) return containing;
        long available=block.getEnd().subtract(entry)+1;
        long probeBytes=Math.min(0x3000L,available);
        if(probeBytes<8) {
            summary.println("NO_PDATA_RANGE_TOO_SMALL\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        Address probeEnd=entry.add(probeBytes-1);
        AddressSet probe=new AddressSet(entry,probeEnd);
        DisassembleCommand cmd=new DisassembleCommand(entry,probe,true);
        boolean ok=cmd.applyTo(currentProgram,monitor);
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(probe,true);
        boolean terminated=false;
        int instructionCount=0;
        while(it.hasNext() && !terminated) {
            Instruction ins=it.next();
            if(ins.getMinAddress().compareTo(entry)<0) continue;
            body.add(ins.getMinAddress(),ins.getMaxAddress());
            instructionCount++;
            String mnemonic=ins.getMnemonicString().toUpperCase(Locale.ROOT);
            if(mnemonic.startsWith("RET") || mnemonic.equals("IRET") ||
               mnemonic.equals("IRETD") || mnemonic.equals("IRETQ")) terminated=true;
        }
        if(!body.contains(entry) || body.getNumAddresses()<8 || !terminated) {
            summary.println("NO_PDATA_LEAF_INCOMPLETE\t"+name+
                "\tRVA=0x"+Long.toHexString(start)+
                "\tBYTES="+body.getNumAddresses()+
                "\tINSNS="+instructionCount+
                "\tRET_FOUND="+terminated+
                "\tDECODE_OK="+ok+
                "\t"+cmd.getStatusMsg());
            return null;
        }
        Iterator<Function> overlaps=currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        Address firstOther=null;
        while(overlaps.hasNext()) {
            Function old=overlaps.next();
            if(!old.getEntryPoint().equals(entry) &&
               old.getEntryPoint().compareTo(entry)>0 &&
               (firstOther==null || old.getEntryPoint().compareTo(firstOther)<0)) {
                firstOther=old.getEntryPoint();
            }
        }
        if(firstOther!=null) {
            body.delete(new AddressSet(firstOther,body.getMaxAddress()));
        }
        if(!body.contains(entry) || body.getNumAddresses()<8) {
            summary.println("NO_PDATA_LEAF_OVERLAP\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        Function made=null;
        try {
            made=currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS);
        } catch(Exception ex) {
            summary.println("NO_PDATA_CREATE_FAILED\t"+name+"\tRVA=0x"+
                Long.toHexString(start)+"\t"+ex.getMessage());
        }
        if(made==null) made=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(made!=null) {
            summary.println("NO_PDATA_LEAF_CREATED\t"+name+
                "\tRVA=0x"+Long.toHexString(start)+
                "\tBYTES="+made.getBody().getNumAddresses()+
                "\tINSNS="+instructionCount);
        }
        return made;
    }

    private Function ensureFunction(long start,String name,PrintWriter summary) throws Exception {
        Address base=currentProgram.getImageBase();
        Address entry=base.add(start);
        Function existing=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(existing!=null && existing.getBody().getNumAddresses()>1) return existing;
        long[] range=ranges.get(start);
        if(range==null) {
            return ensureExecutableLeafWithoutPdata(start,name,summary);
        }
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("NOT_EXECUTABLE\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        Address end=base.add(range[0]-1);
        AddressSet full=new AddressSet(entry,end);
        DisassembleCommand cmd=new DisassembleCommand(entry,full,true);
        boolean ok=cmd.applyTo(currentProgram,monitor);
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(cmd.getDisassembledAddressSet(),true);
        int n=0;
        while(it.hasNext()) {
            Instruction ins=it.next();
            body.add(ins.getMinAddress(),ins.getMaxAddress());
            n++;
        }
        if(!body.contains(entry) || body.getNumAddresses()<5) {
            summary.println("DECODE_FAILED\t"+name+"\tRVA=0x"+Long.toHexString(start)+
                "\tOK="+ok+"\tBYTES="+body.getNumAddresses()+"\t"+cmd.getStatusMsg());
            return null;
        }
        Iterator<Function> overlaps=currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        List<Function> remove=new ArrayList<>();
        while(overlaps.hasNext()) {
            Function f=overlaps.next();
            if(!f.getEntryPoint().equals(entry)) remove.add(f);
        }
        for(Function f:remove) {
            body.delete(f.getBody());
        }
        if(!body.contains(entry)) {
            summary.println("OVERLAP_REMOVED_ENTRY\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        if(existing!=null) currentProgram.getFunctionManager().removeFunction(entry);
        Function f=currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS);
        if(f==null) f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f!=null) summary.println("CREATED\t"+f.getEntryPoint()+"\tBYTES="+f.getBody().getNumAddresses()+"\tINSNS="+n);
        return f;
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        File out=new File(args.length>0?args[0]:"analysis/native-target-seeds");
        out.mkdirs();
        try(PrintWriter summary=new PrintWriter(new File(out,"native-target-seed-summary.txt"),"UTF-8");
            PrintWriter dec=new PrintWriter(new File(out,"native-target-seed-decompilations.txt"),"UTF-8");
            PrintWriter refs=new PrintWriter(new File(out,"native-target-seed-xrefs.txt"),"UTF-8")) {
            loadRanges();
            summary.println("RUNTIME_FUNCTION_COUNT="+ranges.size());
            DecompInterface d=new DecompInterface();
            d.openProgram(currentProgram);
            for(Map.Entry<Long,String> seed:seeds.entrySet()) {
                if(monitor.isCancelled()) break;
                long rva=seed.getKey();
                String label=seed.getValue();
                Function f=ensureFunction(rva,label,summary);
                if(f==null) continue;
                long bytes=f.getBody().getNumAddresses();
                dec.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+bytes+" =====");
                int timeout=bytes>0x8000?90:(bytes>0x3000?60:35);
                DecompileResults result=d.decompileFunction(f,timeout,monitor);
                if(result!=null && result.decompileCompleted() && result.getDecompiledFunction()!=null)
                    dec.println(result.getDecompiledFunction().getC());
                else dec.println("// DECOMPILE_FAILED "+(result==null?"no result":result.getErrorMessage()));
                ReferenceIterator incoming=currentProgram.getReferenceManager().getReferencesTo(f.getEntryPoint());
                int count=0;
                while(incoming.hasNext() && count<256) {
                    Reference ref=incoming.next();
                    Function caller=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                    refs.println("INCOMING\tTARGET=0x"+Long.toHexString(rva)+
                        "\tSITE=0x"+Long.toHexString(ref.getFromAddress().subtract(currentProgram.getImageBase()))+
                        "\tKIND="+ref.getReferenceType()+
                        "\tCALLER="+(caller==null?"<unknown>":caller.getEntryPoint()+" "+caller.getName()));
                    count++;
                }
                summary.println("DECOMPILED\tRVA=0x"+Long.toHexString(rva)+
                    "\tBODY_BYTES="+bytes+"\tINCOMING_REFERENCES="+count);
            }
            d.dispose();
        }
    }
}
