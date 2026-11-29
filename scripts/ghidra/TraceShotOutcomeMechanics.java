// Focused FM27 shot / ball-kick outcome analysis.
// Resolves exact PDATA functions and enclosing functions for interior/thunk targets,
// then exports target callers, callees, and bounded Ghidra decompilations.
import java.io.*;
import java.util.*;
import ghidra.app.cmd.disassemble.DisassembleCommand;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.*;
import ghidra.program.model.listing.*;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.*;

public class TraceShotOutcomeMechanics extends GhidraScript {
    private static final long EXCEPTION_RVA=0x18176000L;
    private static final long EXCEPTION_SIZE=0x1A8710L;
    private static final long MAX_BODY=0x30000L;
    private static final int MAX_CALLERS=180;
    private static final int MAX_CALLEES=96;

    private final NavigableMap<Long,long[]> ranges=new TreeMap<>();
    private final LinkedHashMap<Long,String> targets=new LinkedHashMap<>();
    private final Map<Long,Function> functions=new LinkedHashMap<>();
    private final LinkedHashMap<Long,Function> callers=new LinkedHashMap<>();
    private final LinkedHashSet<Long> callees=new LinkedHashSet<>();

    {
        targets.put(0x14220L,"XG_ACTION_CODE_CONTEXT_DECISION_HELPER");
        targets.put(0xcd950L,"XG_FLAG_GATED_SHOT_ACTION_FACTOR");
        targets.put(0xf340L,"SHOT_ACTION_CONTEXT_PROCESSOR");
        targets.put(0x7e60L,"SHOT_ACTION_CONTEXT_UPSTREAM_CALLER");
        targets.put(0x7760L,"ACTION_DISPATCH_UPSTREAM_CALLER_A");
        targets.put(0x26430L,"ACTION_DISPATCH_UPSTREAM_CALLER_B");
        targets.put(0x2dce0L,"SPATIAL_COORDINATOR_UPSTREAM_CALLER");
        targets.put(0xcae0L,"ACTION_CODE_29_HANDLER");
        targets.put(0xd090L,"ACTION_FALLBACK_DISPATCH_HANDLER");
        targets.put(0x47a5840L,"TACTICAL_ACTION_CONTEXT_BUILDER");
        targets.put(0x47ac490L,"PLAYER_PHASE_POSITION_CONTEXT_BUILDER");
        targets.put(0x104760L,"IP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        targets.put(0x1043b0L,"OOP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        targets.put(0xa6ac0L,"ACTION_CODE_CONTEXT_VALUE_HELPER");
        targets.put(0x103a10L,"PLAYER_ROLE_DUTY_COMPACT_ASSIGNER");
        targets.put(0x2b05590L,"PLAYER_ROLE_DUTY_BLOCK_COPY");
        targets.put(0x185090L,"PLAYER_ROLE_DUTY_BLOCK_BULK_WRITER");
        targets.put(0x42f6660L,"TEAM_SLOT_TO_PLAYER_PHASE_ASSIGNER");
        targets.put(0x42f72a0L,"PLAYER_PHASE_RECORD_REFRESH");
        targets.put(0x49812d0L,"TEAM_PLAYER_SLOT_POPULATION_LOOP");
        targets.put(0x72b20L,"PLAYER_ROLE_PHASE_REFRESH_HELPER");
        targets.put(0x3ad90L,"MATCH_PLAYER_PHASE_PARAMETER_REFRESH");
        targets.put(0x3c720L,"MATCH_PLAYER_PARAMETER_VECTOR_REFRESH");
        targets.put(0x48334d0L,"MATCH_PLAYER_PROBABILITY_PARAMETER_WRITER");
        targets.put(0x46e4740L,"TEAM_SLOT_PARAMETER_MODIFIER");
        targets.put(0x484d320L,"TEAM_SLOT_ROLE_DUTY_ASSIGNMENT_LOOP_A");
        targets.put(0x4969440L,"TEAM_SLOT_ROLE_DUTY_ASSIGNMENT_LOOP_B");
        targets.put(0x473a8e0L,"SPATIAL_ACTION_CANDIDATE_PRODUCER_A");
        targets.put(0x47a3040L,"SPATIAL_ACTION_CANDIDATE_PRODUCER_B");
        targets.put(0x473c7c0L,"SPATIAL_CANDIDATE_ELIGIBILITY_GATE");
        targets.put(0x4744090L,"SPATIAL_CANDIDATE_GEOMETRY_GATE");
        targets.put(0x4731980L,"SPATIAL_ACTION_SEARCH_COORDINATOR");
        targets.put(0x85b0L,"CANDIDATE_COUNT_INCREMENT_WRITER_A");
        targets.put(0x1efb0L,"CANDIDATE_COUNT_INCREMENT_WRITER_B");
        targets.put(0x474d290L,"ACTION_CANDIDATE_SCORER_SELECTOR");
        targets.put(0x4748ad0L,"ACTION_CANDIDATE_SCORE_FACTOR_A");
        targets.put(0x4740b50L,"ACTION_CANDIDATE_SCORE_FACTOR_B");
        targets.put(0x495b300L,"ACTION_CANDIDATE_SCORE_FACTOR_C");
        targets.put(0xccb80L,"ACTION_CANDIDATE_SCORE_FACTOR_D");
        targets.put(0x47b8320L,"SHOT_ACTION_GEOMETRY_RESOLVER");
        targets.put(0x4799140L,"SHOT_ACTION_RESULT_HELPER");
        targets.put(0x4c331d0L,"PLAYER_ACTION_FLAGS_INITIALIZER");
        targets.put(0x20dc0L,"XG_ACTION_CODE_TO_SHOT_ACTION_DISPATCHER");
        targets.put(0x24d50L,"ACTION_BRANCH_9_HANDLER");
        targets.put(0x4be8170L,"ACTION_BRANCH_A_HANDLER");
        targets.put(0x4be7000L,"ACTION_BRANCH_BC_HANDLER");
        targets.put(0x4bea010L,"ACTION_BRANCH_D_HANDLER");
        targets.put(0x4be8b30L,"ACTION_BRANCH_E_HANDLER");
        targets.put(0x4be9c00L,"ACTION_BRANCH_F_HANDLER");
        targets.put(0x46dfe50L,"ACTION_BRANCH_G_HANDLER");
        targets.put(0x46e03a0L,"ACTION_BRANCH_H_HANDLER");
        targets.put(0x248f0L,"SHOT_TARGET_GEOMETRY_HELPER");
        targets.put(0x47b9680L,"SHOT_TARGET_PROBABILITY_HELPER");
        targets.put(0x4986090L,"SHOT_DIRECTION_ANGLE_HELPER");
        targets.put(0x15f3c0L,"SHOT_ACTION_EVENT_ORCHESTRATOR");
        targets.put(0x169150L,"SHOT_ACTION_TIMED_EVENT_WRITER");
        targets.put(0x15050L,"XG_SHOT_DATA_OBJECT_BUILDER");
        targets.put(0x170a0L,"XG_SHOT_DATA_FEATURE_REGISTRY_DISPATCHER");
        targets.put(0x80b40L,"MATCH_TYPED_XG_DATA_COLLECTION_INSERT");
        targets.put(0x80320L,"MATCH_XG_SHOT_EVENT_AND_RECORD_SETUP");
        targets.put(0x610a990L,"XG_SHOT_DATA_TO_PLAYER_ACTION_ADAPTER");
        targets.put(0x47c9d50L,"XG_SHOT_DATA_TICK_COLLECTION_UPDATE");
        targets.put(0x47cac90L,"XG_TICK_COLLECTION_PRE_UPDATE");
        targets.put(0x47ca550L,"XG_TICK_COLLECTION_MAINTENANCE");
        targets.put(0x47cfd80L,"XG_TICK_COLLECTION_PER_TICK_PROCESSOR");
        targets.put(0x168020L,"SHOT_ACTION_EVENT_STATE_HELPER_A");
        targets.put(0x167d20L,"SHOT_ACTION_EVENT_STATE_HELPER_B");
        targets.put(0x165cf0L,"SHOT_ACTION_EVENT_STAT_HELPER");
        targets.put(0x4c00e20L,"SHOT_EVENT_PLAYER_RESULT_HELPER_A");
        targets.put(0x4c00e60L,"SHOT_EVENT_PLAYER_RESULT_HELPER_B");
        targets.put(0x4c01070L,"SHOT_EVENT_CONTEXT_RESULT_HELPER");
        targets.put(0x4c01760L,"SHOT_EVENT_RECORD_WRITER");
        targets.put(0x498d400L,"SHOT_EVENT_CLOCK_PHASE_VALUE_NORMALIZER");
        targets.put(0x4d1f0L,"SHOT_EVENT_CONTEXT_BUILDER");
        targets.put(0x1691c0L,"SHOT_EVENT_PAYLOAD_FINALIZER");
        targets.put(0x164680L,"SHOT_TARGET_REGION_CLASSIFIER");
        targets.put(0x164870L,"SHOT_TARGET_REGION_SUBCLASSIFIER");
        targets.put(0x4d480L,"SHOT_EVENT_CONTEXT_INDEX_LOOKUP");
        targets.put(0x4c01a80L,"SHOT_EVENT_PLAYER_LINK_UPDATE");
        targets.put(0x42dae40L,"SHOT_EVENT_CONTEXT_UPSTREAM_CALLER");
        targets.put(0x166400L,"TEAM_STAT_QUEUE_WRITER");
        targets.put(0x42d2440L,"UBALL_SAMPLE_EVENT_RELEASE_CALLBACK_CANDIDATE");
        targets.put(0x3e4e0L,"GENERIC_MATCH_CLOCKED_TIME_POSITION_SAMPLE_WRITER");
        targets.put(0x42d5df0L,"MATCH_EVENT_SUBSCRIPTION_DISPATCHER");
        targets.put(0x19edd0L,"PLAYER_DIRECTIONAL_SPACE_PREDICTOR_B");
        targets.put(0x42dba60L,"PLAYER_SPATIAL_SAMPLE_CONTEXT_CONSUMER");
        targets.put(0x5dbd0L,"MATCH_TICK_PLAYER_SAMPLE_ORCHESTRATOR");
        targets.put(0x42ddc80L,"SET_PIECE_ATTEMPT_EVENT");
        targets.put(0x28d6e30L,"SET_PIECE_OUTCOME_EVENT");
        targets.put(0x1b6490L,"SHOT_EVENT_DATA_SLOT_A");
        targets.put(0x28d6f60L,"SHOT_EVENT_DATA_SLOT_B");
        targets.put(0x28d6fb0L,"SHOT_EVENT_DATA_SLOT_C");
        targets.put(0x481a6a0L,"ADVANCED_SHOT_ZONE_SPATIAL_PROCESSOR");
        targets.put(0x47e44c0L,"DIRECTION_SPATIAL_CALCULATOR");
        targets.put(0x48a6e20L,"OPPONENT_PREDICTED_POSITION_HELPER");
        targets.put(0x47f1e70L,"PLAYER_TIME_POSITION_SAMPLE_HELPER");
        targets.put(0x47c5350L,"MATCH_STATE_MACHINE_DISPATCHER");
        targets.put(0x42d3910L,"MATCH_PLAYER_MOVEMENT_TICK_DRIVER");
        targets.put(0x4d930L,"SHOT_EVENT_TICK_PHASE_METADATA_WRITER");
    }

    private void loadRanges() throws Exception {
        Address base=currentProgram.getImageBase();
        Address table=base.add(EXCEPTION_RVA);
        for(long i=0;i<EXCEPTION_SIZE/12;i++) {
            Address row=table.add(i*12);
            long b=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row));
            long e=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row.add(4)));
            long u=Integer.toUnsignedLong(currentProgram.getMemory().getInt(row.add(8)));
            if(b<e && e<=currentProgram.getMaxAddress().subtract(base)+1)
                ranges.put(b,new long[]{e,u});
        }
    }

    private long[] rangeContaining(long rva) {
        Map.Entry<Long,long[]> e=ranges.floorEntry(rva);
        if(e!=null && rva<e.getValue()[0]) return new long[]{e.getKey(),e.getValue()[0],e.getValue()[1]};
        return null;
    }

    private Function ensureFunction(long start,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(start);
        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f!=null && f.getBody().getNumAddresses()>1) return f;
        long[] rg=ranges.get(start);
        if(rg==null) {
            summary.println("NO_EXACT_PDATA_RANGE\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("NOT_EXECUTABLE\t"+name+"\tRVA=0x"+Long.toHexString(start));
            return null;
        }
        Address end=currentProgram.getImageBase().add(rg[0]-1);
        AddressSet full=new AddressSet(entry,end);
        DisassembleCommand cmd=new DisassembleCommand(entry,full,true);
        cmd.applyTo(currentProgram,monitor);
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(full,true);
        while(it.hasNext()) {
            Instruction ins=it.next();
            body.add(ins.getMinAddress(),ins.getMaxAddress());
        }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            summary.println("DECODE_TOO_SMALL\t"+name+"\tRVA=0x"+Long.toHexString(start)+"\t"+cmd.getStatusMsg());
            return null;
        }
        Iterator<Function> overlaps=currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        List<Function> remove=new ArrayList<>();
        while(overlaps.hasNext()) {
            Function old=overlaps.next();
            if(!old.getEntryPoint().equals(entry)) remove.add(old);
        }
        for(Function old:remove) currentProgram.getFunctionManager().removeFunction(old.getEntryPoint());
        if(f!=null) {
            try { f.setBody(body); }
            catch(Exception ex) {
                currentProgram.getFunctionManager().removeFunction(entry);
                f=null;
            }
        }
        if(f==null) {
            try { f=currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS); }
            catch(Exception ex) { f=currentProgram.getFunctionManager().getFunctionAt(entry); }
        }
        return f;
    }


    // Some x64 leaf helpers/thunks do not have a .pdata RUNTIME_FUNCTION row.
    // Decode a short executable range from the exact direct-call target and
    // stop at the first function terminator instead of silently losing it.
    private Function ensureLeafWithoutPdata(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("NO_PDATA_NOT_EXECUTABLE\t"+name+"\tRVA=0x"+Long.toHexString(rva));
            return null;
        }
        Function existing=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(existing!=null && existing.getBody().getNumAddresses()>1) return existing;
        long maxBytes=Math.min(0x100L,block.getEnd().subtract(entry)+1);
        Address probeEnd=entry.add(maxBytes-1);
        AddressSet probe=new AddressSet(entry,probeEnd);
        DisassembleCommand cmd=new DisassembleCommand(entry,probe,true);
        cmd.applyTo(currentProgram,monitor);
        AddressSet body=new AddressSet();
        InstructionIterator it=currentProgram.getListing().getInstructions(probe,true);
        boolean terminated=false;
        while(it.hasNext() && !terminated) {
            Instruction ins=it.next();
            body.add(ins.getMinAddress(),ins.getMaxAddress());
            String m=ins.getMnemonicString().toUpperCase(Locale.ROOT);
            if(m.startsWith("RET") || m.equals("IRET") || m.equals("IRETD") ||
               m.equals("IRETQ") || m.equals("JMP")) terminated=true;
        }
        if(!body.contains(entry) || body.getNumAddresses()<2) {
            summary.println("NO_PDATA_LEAF_DECODE_FAILED\t"+name+
                "\tRVA=0x"+Long.toHexString(rva)+"\t"+cmd.getStatusMsg());
            return null;
        }
        Iterator<Function> overlaps=currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        List<Function> remove=new ArrayList<>();
        while(overlaps.hasNext()) {
            Function old=overlaps.next();
            if(!old.getEntryPoint().equals(entry)) remove.add(old);
        }
        for(Function old:remove) currentProgram.getFunctionManager().removeFunction(old.getEntryPoint());
        Function f=existing;
        if(f!=null) {
            try { f.setBody(body); }
            catch(Exception ex) {
                currentProgram.getFunctionManager().removeFunction(entry);
                f=null;
            }
        }
        if(f==null) {
            try { f=currentProgram.getFunctionManager().createFunction(name,entry,body,SourceType.ANALYSIS); }
            catch(Exception ex) { f=currentProgram.getFunctionManager().getFunctionAt(entry); }
        }
        summary.println("NO_PDATA_LEAF_DECODED\t"+name+"\tRVA=0x"+Long.toHexString(rva)+
            "\tBYTES="+body.getNumAddresses()+"\tTERMINATOR="+terminated);
        return f;
    }

    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        return n>0x8000?90:(n>0x3000?60:(n>0x800?35:20));
    }

    private void decompile(Function f,DecompInterface d,PrintWriter out,String label) {
        long bytes=f.getBody().getNumAddresses();
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+bytes+" =====");
        if(bytes>MAX_BODY) { out.println("// SKIPPED_OVERSIZE"); return; }
        DecompileResults r=d.decompileFunction(f,timeout(f),monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"no result":r.getErrorMessage()));
    }

    private void collectFunction(Function f,PrintWriter refs) {
        long from=f.getEntryPoint().subtract(currentProgram.getImageBase());
        InstructionIterator it=currentProgram.getListing().getInstructions(f.getBody(),true);
        while(it.hasNext()) {
            Instruction ins=it.next();
            for(Reference ref:currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                if(!ref.getReferenceType().isCall()) continue;
                try {
                    long to=ref.getToAddress().subtract(currentProgram.getImageBase());
                    if(to>=0) {
                        callees.add(to);
                        refs.println("OUTGOING_CALL\tFROM=0x"+Long.toHexString(from)+
                            "\tSITE=0x"+Long.toHexString(ins.getAddress().subtract(currentProgram.getImageBase()))+
                            "\tTO=0x"+Long.toHexString(to));
                    }
                } catch(Exception ignored) {}
            }
        }
    }

    private void collectTargetIncoming(long targetRva,String label,PrintWriter refs) {
        Address target=currentProgram.getImageBase().add(targetRva);
        ReferenceIterator incoming=currentProgram.getReferenceManager().getReferencesTo(target);
        int count=0;
        while(incoming.hasNext() && count<MAX_CALLERS) {
            Reference ref=incoming.next();
            Function caller=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
            long from=ref.getFromAddress().subtract(currentProgram.getImageBase());
            refs.println("TARGET_INCOMING\tTARGET=0x"+Long.toHexString(targetRva)+
                "\tLABEL="+label+"\tSITE=0x"+Long.toHexString(from)+
                "\tKIND="+ref.getReferenceType()+
                "\tCALLER="+(caller==null?"<unknown>":caller.getEntryPoint()+" "+caller.getName()));
            if(caller!=null && !caller.getEntryPoint().equals(target))
                callers.put(caller.getEntryPoint().subtract(currentProgram.getImageBase()),caller);
            count++;
        }
    }

    // The native Capstone pass sees direct CALL xrefs even when Ghidra's
    // reference manager has not disassembled the caller yet. Import those exact
    // caller RVAs so the focused pass can recover argument/object provenance.
    private void collectScannerCallers(File outDir,PrintWriter summary) throws Exception {
        File tsv=new File(outDir,"native-target-call-xrefs.tsv");
        if(!tsv.isFile()) {
            summary.println("SCANNER_CALL_XREFS_MISSING="+tsv.getAbsolutePath());
            return;
        }
        Set<Long> focusTargets=new HashSet<>(Arrays.asList(0x3e4e0L,0x42d5df0L,0x42dba60L,0x1691c0L,0x80320L,0x610a990L,0x80b40L,0x14220L,0xcd950L,0xf340L,0x473a8e0L,0x47a3040L,0x473c7c0L,0x4744090L,0x4731980L,0x85b0L,0x1efb0L,0x2dce0L,0xcae0L,0xd090L,0x47a5840L,0x47ac490L,0x104760L,0x1043b0L,0xa6ac0L,0x103a10L,0x2b05590L,0x185090L,0x42f6660L,0x42f72a0L,0x49812d0L,0x72b20L,0x47b8320L,0x4799140L,0x4c331d0L,0x15f3c0L,0x169150L,0x20dc0L,0x24d50L,0x4be8170L,0x4be7000L,0x4bea010L,0x4be8b30L,0x4be9c00L,0x46dfe50L,0x46e03a0L,0x248f0L,0x47b9680L,0x4986090L,0x170a0L,0x15050L,0x168020L,0x167d20L,0x165cf0L,0x4c00e20L,0x4c00e60L,0x4c01070L));
        int accepted=0;
        try(BufferedReader br=new BufferedReader(new FileReader(tsv))) {
            String line=br.readLine(); // header
            while((line=br.readLine())!=null) {
                String[] c=line.split("\\t");
                if(c.length<8) continue;
                if(!"CALL".equalsIgnoreCase(c[2])) continue;
                long target;
                long caller;
                try {
                    target=Long.decode(c[1]);
                    caller=Long.decode(c[5]);
                } catch(Exception ex) { continue; }
                if(!focusTargets.contains(target)) continue;
                long[] rg=rangeContaining(caller);
                if(rg==null || rg[0]!=caller) {
                    summary.println("SCANNER_CALLER_NO_EXACT_PDATA\tTARGET=0x"+
                        Long.toHexString(target)+"\tCALLER=0x"+Long.toHexString(caller));
                    continue;
                }
                Function cf=ensureFunction(caller,"SAMPLE_WRITER_CALLER_"+Long.toHexString(caller),summary);
                if(cf!=null) {
                    callers.put(caller,cf);
                    summary.println("SCANNER_CALLER_IMPORTED\tTARGET=0x"+
                        Long.toHexString(target)+"\tCALLER=0x"+Long.toHexString(caller)+
                        "\tCALLSITE="+c[0]);
                    accepted++;
                }
            }
        }
        summary.println("SCANNER_CALLERS_IMPORTED="+accepted);
    }

    private void collectFieldOffsetCallers(File outDir,PrintWriter summary) throws Exception {
        File tsv=new File(new File(outDir,"field-offset"),"native-field-offset-xrefs.tsv");
        if(!tsv.isFile()) {
            summary.println("FIELD_OFFSET_XREFS_MISSING="+tsv.getAbsolutePath());
            return;
        }
        Set<Long> imported=new HashSet<>();
        int accepted=0;
        try(BufferedReader br=new BufferedReader(new FileReader(tsv))) {
            String line=br.readLine(); // header
            while((line=br.readLine())!=null) {
                String[] c=line.split("\\t");
                if(c.length<5) continue;
                // Import only functions that append candidate records by writing
                // the +0x548 candidate count. Broad +0x6D90 consumers were
                // already traced; avoid repeating unrelated flag/event readers.
                if(!"0x548".equalsIgnoreCase(c[0]) || !c[5].toLowerCase(Locale.ROOT).startsWith("inc dword ptr")) continue;
                long caller;
                try { caller=Long.decode(c[2]); }
                catch(Exception ex) { continue; }
                if(!imported.add(caller) || callers.containsKey(caller)) continue;
                long[] rg=rangeContaining(caller);
                if(rg==null || rg[0]!=caller) {
                    summary.println("CANDIDATE_COUNT_WRITER_NO_EXACT_PDATA\\tRVA=0x"+Long.toHexString(caller));
                    continue;
                }
                Function cf=ensureFunction(caller,"CANDIDATE_COUNT_WRITER_"+Long.toHexString(caller),summary);
                if(cf!=null) {
                    callers.put(caller,cf);
                    summary.println("CANDIDATE_COUNT_WRITER_IMPORTED\\tOFFSET="+c[0]+"\\tCALLER=0x"+
                        Long.toHexString(caller)+"\\tACCESS="+c[1]+"\\tSITE="+c[4]);
                    accepted++;
                }
            }
        }
        summary.println("CANDIDATE_COUNT_INCREMENT_WRITERS_IMPORTED="+accepted);
    }

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        File out=new File(args.length>0?args[0]:"analysis/shot-outcome");
        out.mkdirs();
        try(PrintWriter summary=new PrintWriter(new File(out,"shot-outcome-summary.txt"),"UTF-8");
            PrintWriter refs=new PrintWriter(new File(out,"shot-outcome-xrefs.txt"),"UTF-8");
            PrintWriter dec=new PrintWriter(new File(out,"shot-outcome-decompilations.txt"),"UTF-8");
            PrintWriter asm=new PrintWriter(new File(out,"shot-outcome-address-resolution.txt"),"UTF-8")) {
            loadRanges();
            summary.println("RUNTIME_FUNCTION_RANGES="+ranges.size());
            DecompInterface d=new DecompInterface();
            d.openProgram(currentProgram);
            Map<Long,Function> uniqueFunctions=new LinkedHashMap<>();

            for(Map.Entry<Long,String> e:targets.entrySet()) {
                if(monitor.isCancelled()) break;
                long rva=e.getKey();
                String label=e.getValue();
                long[] containing=rangeContaining(rva);
                Function f=null;
                if(containing!=null) {
                    long start=containing[0];
                    String resolvedLabel=(start==rva?label:label+"_ENCLOSING_FUNCTION");
                    f=ensureFunction(start,resolvedLabel,summary);
                    asm.println("TARGET\tRVA=0x"+Long.toHexString(rva)+
                        "\tLABEL="+label+
                        "\tRANGE_START=0x"+Long.toHexString(start)+
                        "\tRANGE_END=0x"+Long.toHexString(containing[1])+
                        "\tUNWIND=0x"+Long.toHexString(containing[2])+
                        "\tEXACT_ENTRY="+(start==rva));
                    if(start!=rva)
                        summary.println("INTERIOR_TARGET\t"+label+"\tTARGET=0x"+
                            Long.toHexString(rva)+"\tENCLOSING_FUNCTION=0x"+
                            Long.toHexString(start)+"\tEND=0x"+Long.toHexString(containing[1]));
                    if(f!=null) {
                        uniqueFunctions.putIfAbsent(start,f);
                        collectFunction(f,refs);
                    }
                } else {
                    f=ensureLeafWithoutPdata(rva,label,summary);
                    asm.println("NO_PDATA_CONTAINING_RANGE\tRVA=0x"+
                        Long.toHexString(rva)+"\tLABEL="+label+
                        "\tLEAF_DECODE="+(f!=null));
                    if(f!=null) {
                        uniqueFunctions.putIfAbsent(rva,f);
                        collectFunction(f,refs);
                    }
                }
                collectTargetIncoming(rva,label,refs);
            }

            int seedCount=0;
            for(Map.Entry<Long,Function> e:uniqueFunctions.entrySet()) {
                if(monitor.isCancelled()) break;
                decompile(e.getValue(),d,dec,"SHOT_SEED_OR_ENCLOSING_"+Long.toHexString(e.getKey()));
                seedCount++;
            }

            collectScannerCallers(out,summary);
            collectFieldOffsetCallers(out,summary);

            int callerCount=0;
            List<Map.Entry<Long,Function>> callerSnapshot=new ArrayList<>(callers.entrySet());
            for(Map.Entry<Long,Function> e:callerSnapshot) {
                if(monitor.isCancelled() || callerCount>=MAX_CALLERS) break;
                decompile(e.getValue(),d,dec,"SHOT_TARGET_CALLER_"+Long.toHexString(e.getKey()));
                callerCount++;
            }

            int calleeCount=0;
            for(Long rva:new ArrayList<Long>(callees)) {
                if(monitor.isCancelled() || calleeCount>=MAX_CALLEES) break;
                long[] range=rangeContaining(rva);
                if(range==null || range[0]!=rva || uniqueFunctions.containsKey(rva)) continue;
                Function f=ensureFunction(rva,"SHOT_DIRECT_CALLEE_"+Long.toHexString(rva),summary);
                if(f==null) continue;
                decompile(f,d,dec,"SHOT_DIRECT_CALLEE_"+Long.toHexString(rva));
                calleeCount++;
            }
            summary.println("UNIQUE_SEED_OR_ENCLOSING_FUNCTIONS="+seedCount);
            summary.println("UNIQUE_TARGET_CALLERS="+callers.size());
            summary.println("CALLERS_DECOMPILED="+callerCount);
            summary.println("DIRECT_CALLEES_DECOMPILED="+calleeCount);
            decompDispose:
            d.dispose();
        }
    }
}
