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

public class TracePlayerPositionCommit extends GhidraScript {
    private static final long EXCEPTION_RVA=0x18176000L;
    private static final long EXCEPTION_SIZE=0x1A8710L;
    private static final long MAX_BODY=0x30000L;
    private static final int MAX_CALLERS=80;
    private static final int MAX_CALLEES=96;

    private final NavigableMap<Long,long[]> ranges=new TreeMap<>();
    private final LinkedHashMap<Long,String> targets=new LinkedHashMap<>();
    private final Map<Long,Function> functions=new LinkedHashMap<>();
    private final LinkedHashMap<Long,Function> callers=new LinkedHashMap<>();
    private final LinkedHashSet<Long> callees=new LinkedHashSet<>();

    {
        targets.put(0x2afb290L,"MATCH_PLAYER_CURRENT_POSITION_COMMIT_ROUTINE");
        targets.put(0x4c80L,"PLAYER_TIME_POSITION_SAMPLE_COMPONENT_WRITER");
        targets.put(0x48acfd0L,"CANDIDATE_SAMPLE_SPATIAL_RESOLVER");
        targets.put(0x48adc70L,"CANDIDATE_OUTPUT_RECORD_BUILDER");
        targets.put(0x494aa30L,"TIME_INDEXED_CANDIDATE_INDEX_RESOLVER");
        targets.put(0x47f2120L,"ACCEPTED_MOVEMENT_SPATIAL_POSTPROCESSOR");
        targets.put(0x4707aa0L,"MOVEMENT_HISTORY_VALIDITY_GATE");
        targets.put(0x42dde90L,"PLAYER_POSITION_SAMPLE_OUTPUT_BRANCH");
        targets.put(0x4712710L,"PLAYER_SAMPLE_RING_STORAGE_ALLOCATOR");
        targets.put(0x33320L,"PLAYER_SAMPLE_WRITER_CALLER_A");
        targets.put(0x96270L,"PLAYER_SAMPLE_WRITER_CALLER_B");
        targets.put(0x4936080L,"TIME_SPACE_CANDIDATE_BUILDER_RANKER");
        targets.put(0x4914f00L,"PLAYER_TIME_POSITION_HISTORY_READER");
        targets.put(0x2b08730L,"HISTORY_SAMPLE_VECTOR_COMPOSER");
        targets.put(0x92cc70L,"DIRECTION_SEARCH_HELPER_A");
        targets.put(0x92ceb0L,"DIRECTION_SEARCH_HELPER_B");
        targets.put(0x800c40L,"DIRECTION_SEARCH_PHASE_HELPER");
        targets.put(0x8b2cd0L,"DIRECTION_SEARCH_CONTEXT_BUILDER");
        targets.put(0xbc560L,"PLAYER_ROLE_DIRECTION_SEARCH_CALLER_ORCHESTRATOR");
        targets.put(0x485ca40L,"CANDIDATE_ACTION_PIPELINE_UPSTREAM");
        targets.put(0x4862cb0L,"CANDIDATE_TO_ACTION_OUTPUT_PIPELINE");        targets.put(0x47c5350L,"MATCH_STATE_MACHINE_TICK_DISPATCHER");
                targets.put(0x47c58c0L,"MATCH_BALL_TICK_UPDATE_ROUTINE");
                targets.put(0x47ba760L,"MATCH_BALL_TIME_POSITION_SAMPLE_UPDATE");
                targets.put(0x47bc8a0L,"MATCH_BALL_SAMPLE_PREPROCESSOR");
                targets.put(0x47bac10L,"MATCH_BALL_SAMPLE_ADVANCE_HELPER");
                targets.put(0x47d3650L,"MATCH_BALL_TICK_PHASE_HELPER");
                targets.put(0x47c9600L,"MATCH_BALL_TIME_INDEX_SAMPLE_READER");
        targets.put(0x103a10L,"IP_ROLE_DUTY_COMPACT_ID_WRITER");
        targets.put(0x104760L,"IP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        targets.put(0x1043b0L,"OOP_ROLE_DUTY_COMPACT_ID_CONVERTER");
        targets.put(0xa79a0L,"IP_STOPPER_DUTY_BEHAVIOR_GATE");
        targets.put(0xa8f70L,"OOP_TRACKING_ROLE_BEHAVIOR_GATE");
        targets.put(0x48b68d0L,"IP_ROLE_DUTY_MOVEMENT_BEHAVIOR_GATE");
        targets.put(0xc6a70L,"MATCH_BALL_SAMPLE_TIME_AVAILABILITY_GATE");
        targets.put(0xc6e50L,"BALL_TO_PLAYER_CANDIDATE_REACHABILITY_GATE");
        targets.put(0x48a6e20L,"BALL_SAMPLE_TO_PLAYER_DISTANCE_RESOLVER");
        targets.put(0x47c8120L,"MATCH_BALL_TIME_INTERPOLATED_SAMPLE_READER");
        targets.put(0x47c82c0L,"MATCH_BALL_SAMPLE_CURSOR_ADVANCER");
        targets.put(0x497c730L,"POST_ARBITRATION_PLAYER_SPATIAL_CONTEXT_READER");
        targets.put(0x492a2b0L,"PLAYER_CURRENT_POSITION_ROLE_CONTEXT_READER");
        targets.put(0x49263e0L,"PLAYER_POSITION_TIME_PHASE_CONTEXT_READER");
        targets.put(0x48a8440L,"ACCEPTED_MOVEMENT_RECORD_SPATIAL_CONSUMER");
        targets.put(0x42d3910L,"MATCH_LEVEL_PLAYER_POSITION_COMMIT_STAGE");
        targets.put(0x42d58e0L,"MATCH_MOVEMENT_TICK_POSITION_COMMIT_STAGE");
        targets.put(0x61660L,"CANDIDATE_TO_PLAYER_MOVEMENT_HANDOFF");
        targets.put(0x4856010L,"PLAYER_ACCEPTED_MOVEMENT_RECORD_CONSUMER");
        targets.put(0x489dea0L,"PER_PLAYER_MOVEMENT_CANDIDATE_UPDATE");
        targets.put(0x4915090L,"PLAYER_MOVEMENT_CANDIDATE_ACCEPTANCE_READER");
        targets.put(0x4911c10L,"PLAYER_MOVEMENT_ACTION_OUTPUT_BUILDER");
        targets.put(0x4863c40L,"PLAYER_MOVEMENT_ACTION_OUTPUT_DISPATCHER");
        targets.put(0x4850710L,"PLAYER_MOVEMENT_ACTION_TABLE_ORCHESTRATOR");
        targets.put(0x11d910L,"PLAYER_ACTION_RECORD_APPLIER");
        targets.put(0x85e350L,"PLAYER_ACTION_TABLE_POSTPROCESSOR");
        targets.put(0xa32e0L,"PLAYER_ACTION_TABLE_ROW_FINALIZER");
        targets.put(0x4814870L,"ADVANCED_CENTRE_BACK_PRESSING_CANDIDATE_GATE");
        targets.put(0x4769eb0L,"PLAYER_DIRECTIONAL_SPATIAL_CANDIDATE_GENERATOR");
        targets.put(0x48ff9a0L,"MOVEMENT_ACTION_BRANCH_A_48FF9A0");
        targets.put(0x48e6320L,"MOVEMENT_ACTION_BRANCH_B_48E6320");
        targets.put(0x48930d0L,"MOVEMENT_ACTION_BRANCH_C_48930D0");
        targets.put(0x48ee030L,"MOVEMENT_ACTION_BRANCH_D_48EE030");
        targets.put(0xa6ac0L,"MOVEMENT_ACTION_RECORD_EMITTER_A6AC0");
        targets.put(0x878680L,"MOVEMENT_ACTION_CONTEXT_GATE_878680");
        targets.put(0x92e000L,"MOVEMENT_ACTION_TIME_CONTEXT_HELPER_92E000");
    }

    private void dumpConstant(long va,String label,PrintWriter out) throws Exception {
        Address a=toAddr(va);
        out.println("\\nCONSTANT "+label+" VA="+a+" RVA=0x"+Long.toHexString(va-currentProgram.getImageBase().getOffset()));
        for(int i=0;i<4;i++) {
            Address p=a.add(i*4);
            int bits=currentProgram.getMemory().getInt(p);
            out.println("DWORD+"+(i*4)+"=0x"+Integer.toHexString(bits)+
                " FLOAT="+Float.intBitsToFloat(bits));
        }
        ReferenceIterator it=currentProgram.getReferenceManager().getReferencesTo(a);
        while(it.hasNext()) {
            Reference ref=it.next();
            out.println("XREF_FROM="+ref.getFromAddress()+" TYPE="+ref.getReferenceType());
        }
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

    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        File out=new File(args.length>0?args[0]:"analysis/spatial-history");
        out.mkdirs();
        try(PrintWriter summary=new PrintWriter(new File(out,"player-position-commit-summary.txt"),"UTF-8");
            PrintWriter refs=new PrintWriter(new File(out,"player-position-commit-xrefs.txt"),"UTF-8");
            PrintWriter dec=new PrintWriter(new File(out,"player-position-commit-decompilations.txt"),"UTF-8");
            PrintWriter asm=new PrintWriter(new File(out,"player-position-commit-address-resolution.txt"),"UTF-8");
            PrintWriter constants=new PrintWriter(new File(out,"attack-role-spatial-constants.txt"),"UTF-8")) {
            dumpConstant(0x184F6CB54L,"ATTACK_DUTY_SPECIAL_SCALE",constants);
            dumpConstant(0x184E51DC0L,"SUPPORT_DUTY_COEFFICIENT_TABLE",constants);
            dumpConstant(0x184CA58E0L,"FREE_ROLE_DIRECTION_SCORE_COEFFICIENT",constants);
            dumpConstant(0x184C609A4L,"DEFAULT_DIRECTION_SCORE_COEFFICIENT",constants);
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
                decompile(e.getValue(),d,dec,"PLAYER_POSITION_COMMIT_SEED_OR_ENCLOSING_"+Long.toHexString(e.getKey()));
                seedCount++;
            }

            int callerCount=0;
            List<Map.Entry<Long,Function>> callerSnapshot=new ArrayList<>(callers.entrySet());
            for(Map.Entry<Long,Function> e:callerSnapshot) {
                if(monitor.isCancelled() || callerCount>=MAX_CALLERS) break;
                decompile(e.getValue(),d,dec,"PLAYER_POSITION_COMMIT_TARGET_CALLER_"+Long.toHexString(e.getKey()));
                callerCount++;
            }

            int calleeCount=0;
            for(Long rva:new ArrayList<Long>(callees)) {
                if(monitor.isCancelled() || calleeCount>=MAX_CALLEES) break;
                long[] range=rangeContaining(rva);
                if(range==null || range[0]!=rva || uniqueFunctions.containsKey(rva)) continue;
                Function f=ensureFunction(rva,"PLAYER_POSITION_COMMIT_DIRECT_CALLEE_"+Long.toHexString(rva),summary);
                if(f==null) continue;
                decompile(f,d,dec,"PLAYER_POSITION_COMMIT_DIRECT_CALLEE_"+Long.toHexString(rva));
                calleeCount++;
            }
            summary.println("UNIQUE_SEED_OR_ENCLOSING_FUNCTIONS="+seedCount);
            summary.println("UNIQUE_TARGET_CALLERS="+callers.size());
            summary.println("CALLERS_DECOMPILED="+callerCount);
            summary.println("DIRECT_CALLEES_DECOMPILED="+calleeCount);
            decompDispose:
            d.dispose();
            constants.flush();
            constants.close();
        }
    }
}
