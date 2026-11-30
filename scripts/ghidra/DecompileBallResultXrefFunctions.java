// Decompile containing functions for x64 code references to native RTTI objects.
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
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
import ghidra.program.model.symbol.SourceType;
import ghidra.program.model.symbol.Reference;

public class DecompileBallResultXrefFunctions extends GhidraScript {
    private static final int MAX_FUNCTIONS = 160;
    private static final long MAX_BODY_BYTES = 0x30000L;

    private static class Caller {
        long start;
        long end;
        Set<String> targets = new LinkedHashSet<>();
        Set<String> kinds = new LinkedHashSet<>();
    }

    private int priority(String name) {
        String s=name.toUpperCase();
        // Focused FM27 ball/event-to-result investigation: do not silently
        // discard the explicitly selected event writers, outcome evaluators,
        // dispatchers, or geometric contact consumers from the decompile set.
        if (s.contains("SHOT_EVENT_RECORD_WRITER") ||
            s.contains("PLAYER_TEAM_EVENT_SCORER") ||
            s.contains("GRADED_OUTCOME_EVALUATOR") ||
            s.contains("INTERACTION_ORCHESTRATOR") ||
            s.contains("INTERACTION_STATE_UPDATER") ||
            s.contains("EVENT_PAYLOAD_DISPATCH") ||
            s.contains("EVENT_CODE_75_HANDLER") ||
            s.contains("TEAM_EVENT_QUEUE_WRITER") ||
            s.contains("RECENT_PLAYER_EVENT_UPDATER") ||
            s.contains("HISTORY_EVENT_CONSUMER") ||
            s.contains("BALL_POLYGON_FACE_SWEEP_INTERSECTION") ||
            s.contains("BALL_SWEPT_VOLUME_CONTACT_RESOLVER") ||
            s.contains("BALL_GEOMETRY_CONTACT_RESPONSE_HELPER") ||
            s.contains("BALL_WORLD_GEOMETRY_CONTACT_RESOLVER") ||
            s.contains("BALL_TIME_POSITION_SAMPLE_UPDATE") ||
            s.contains("BALL_SAMPLE_TIME_ANCHOR_POSTPROCESSOR") ||
            s.contains("BALL_TIME_INDEX_SAMPLE_READER") ||
            s.contains("MATCH_BALL_SAMPLE_EVENT_DISPATCH") ||
            s.contains("MATCH_EVENT_SUBSCRIPTION_DISPATCHER") ||
            s.contains("UBALL_SAMPLE_EVENT_RELEASE_CALLBACK") ||
            s.contains("MATCH_BALL_TICK_UPDATE_ROUTINE") ||
            s.contains("MATCH_BALL_TICK_PHASE_HELPER") ||
            s.contains("MATCH_BALL_WORLD_GEOMETRY_CONTACT_RESOLVER")) return -40;
        // Prioritize dynamic owners of the role-sensitive angular search and
        // the conditional time-position sample writer; these are current blockers.
        if (s.contains("PLAYER_CURRENT_POSITION_ROLE_CONTEXT_READER") ||
            s.contains("PLAYER_POSITION_TIME_PHASE_CONTEXT_READER") ||
            s.contains("POST_ARBITRATION_PLAYER_SPATIAL_CONTEXT_READER") ||
            s.contains("ACCEPTED_MOVEMENT_RECORD_SPATIAL_CONSUMER") ||
            s.contains("TIME_SPACE_CANDIDATE_BUILDER_RANKER") ||
            s.contains("DIRECTION_SEARCH_HELPER") ||
            s.contains("DIRECTION_SEARCH_PHASE_HELPER") ||
            s.contains("DIRECTION_SEARCH_CONTEXT_BUILDER") ||
            s.contains("PLAYER_ROLE_SENSITIVE_DIRECTION_SEARCH") ||
            s.contains("PLAYER_ROLE_DIRECTION_SEARCH_CALLER_ORCHESTRATOR") ||
            s.contains("CANDIDATE_ACTION_PIPELINE_UPSTREAM") ||
            s.contains("CANDIDATE_TO_ACTION_OUTPUT_PIPELINE") ||
            s.contains("BALL_TO_PLAYER_CANDIDATE_REACHABILITY_GATE") ||
            s.contains("BALL_SAMPLE_TIME_AVAILABILITY_GATE") ||
            s.contains("BALL_SAMPLE_TO_PLAYER_DISTANCE_RESOLVER") ||
            s.contains("MATCH_BALL_TIME_INTERPOLATED_SAMPLE_READER") ||
            s.contains("MATCH_BALL_SAMPLE_CURSOR_ADVANCER") ||
            s.contains("PLAYER_MOVEMENT_ACTION_TABLE_ORCHESTRATOR") ||
            s.contains("PLAYER_ACTION_RECORD_APPLIER") ||
            s.contains("PLAYER_ACTION_TABLE_POSTPROCESSOR") ||
            s.contains("PLAYER_ACTION_TABLE_ROW_FINALIZER") ||
            s.contains("ADVANCED_CENTRE_BACK_PRESSING_CANDIDATE_GATE")) return -37;
        if (s.contains("PLAYER_POSITION_SAMPLE_OUTPUT_BRANCH") ||
            s.contains("PLAYER_TIME_POSITION_SAMPLE_COMPONENT_WRITER") ||
            s.contains("PLAYER_SAMPLE_RING_STORAGE_ALLOCATOR") ||
            s.contains("PLAYER_SAMPLE_WRITER_CALLER")) return -33;
        // These specific callers are the bottleneck for proving whether the
        // current-position writer belongs to the match tick/update path.
        // Rank them above generic memcpy/candidate-record callsites.
        if (s.contains("MATCH_PLAYER_CURRENT_POSITION_COMMIT_ROUTINE") ||
            s.contains("MATCH_LEVEL_PLAYER_POSITION_COMMIT_STAGE") ||
            s.contains("MATCH_MOVEMENT_TICK_POSITION_COMMIT_STAGE")) return -28;
        if (s.contains("MATCH_PLAYER_IP_ROLE_COMPACT_ID") ||
            s.contains("MATCH_PLAYER_IP_DUTY_COMPACT_ID") ||
            s.contains("MATCH_PLAYER_OOP_ROLE_COMPACT_ID") ||
            s.contains("MATCH_PLAYER_OOP_DUTY_COMPACT_ID")) return -24;
        if (s.contains("MATCH_PLAYER_IP_ROLE_DUTY_CONTEXT_BLOCK")) return -22;
        if (s.contains("PLAYER_TACTICAL_SPATIAL_CONTEXT_BUILDER") ||
            s.contains("CANDIDATE_STATE_UPDATE_LOOP") ||
            s.contains("PER_PLAYER_CANDIDATE_STATE_ORCHESTRATOR") ||
            s.contains("CENTRAL_CANDIDATE_STATE_BUILDER") ||
            s.contains("CANDIDATE_STATE_SELECTOR") ||
            s.contains("PLAYER_PHASE_TACTIC_REFRESH_HELPER") ||
            s.contains("CANDIDATE_ACCEPTANCE_OUTPUT_DRIVER") ||
            s.contains("CANDIDATE_TO_MATCH_PLAYER_HANDOFF")) return -20;
        if (s.contains("PLAYER_SPATIAL_DIRECTION_CANDIDATE_ENGINE") ||
            s.contains("PLAYER_TIME_POSITION_SAMPLE_INTERPOLATOR") ||
            s.contains("PLAYER_MOVEMENT_RECORD_ROLE_PI_GATE") ||
            s.contains("PLAYER_POSITION_PHASE_BEHAVIOR_GATE") ||
            s.contains("MATCH_PLAYER_MOVEMENT_RECORD_FILTER") ||
            s.contains("MATCH_PLAYER_ROLE_TACTIC_SPATIAL_PROCESSOR")) return -18;
        if (s.contains("MATCH_PLAYER_SAMPLE_VECTOR_SCALAR_CANDIDATE") ||
            s.contains("MATCH_PLAYER_TIME_POSITION_SAMPLE_COMPONENT") ||
            s.contains("MATCH_PLAYER_SAMPLE_DIRECTION_INDEX") ||
            s.contains("MATCH_PLAYER_SAMPLE_TICK_METADATA") ||
            s.contains("MATCH_PLAYER_ACCEPTED_MOVEMENT_RECORD") ||
            s.contains("MATCH_PLAYER_TIME_POSITION_SAMPLE_TIME")) return -29;
        if (s.contains("PLAYER_DIRECTION_AND_POSITION_FIELD_WRITER_CANDIDATE") ||
            s.contains("PLAYER_DIRECTION_FIELD_WRITER_CANDIDATE") ||
            s.contains("PLAYER_SCALAR_SAMPLE_FIELD_WRITER_CANDIDATE") ||
            s.contains("PLAYER_POSITION_DIRECTION_FIELD_INITIALIZER") ||
            s.contains("PLAYER_SPATIAL_SCALAR_FIELD_WRITER_CANDIDATE")) return -30;
        if (s.contains("PLAYER_MOVEMENT_ACTION_OUTPUT_BUILDER") ||
            s.contains("PLAYER_CANDIDATE_STATE_BUILDER") ||
            s.contains("PLAYER_PHASE_CANDIDATE_PROCESSOR") ||
            s.contains("PLAYER_ROLE_PHASE_SPATIAL_CONSUMER") ||
            s.contains("PLAYER_SPATIAL_SAMPLE_ADJUSTER_CALLER") ||
            s.contains("PLAYER_DIRECTION_OPPONENT_SPATIAL_CALCULATOR") ||
            s.contains("PLAYER_CANDIDATE_SAMPLE_RANKER") ||
            s.contains("PLAYER_DIRECTION_INDEX_GETTER") ||
            s.contains("PLAYER_POSITION_SAMPLE_READER_CALLER")) return -28;
        if (s.contains("SPATIAL_HISTORY_RING_SAMPLE_WRITER") ||
            s.contains("MATCH_HISTORY_RING_SAMPLE_STREAM_WRITER")) return -26;
        if (s.contains("HISTORY_SAMPLE_MULTI_CALLER_FUNCTION") ||
            s.contains("HISTORY_SAMPLE_CONSUMER_CANDIDATE") ||
            s.contains("PLAYER_SPATIAL_HISTORY_SAMPLE_CALLER") ||
            s.contains("MATCH_BALL_HISTORY") ||
            s.contains("MATCH_BALL_SAMPLE")) return -25;
        if (s.contains("MATCH_TICK_EVENT_ROUTER")) return -16;
        if (s.contains("MATCH_STATE_MACHINE_TICK_ADVANCE") ||
            s.contains("MATCH::PLAY") ||
            s.contains("ITERATE_ONE_SLICE") ||
            s.contains("MATCH_BALL")) return -15;
        if (s.contains("MATCH_STATE_MACHINE_TICK_DISPATCHER")) return -13;
        if (s.contains("MATCH_LEVEL_PLAYER_MOVEMENT_TICK_DRIVER")) return -12;
        if (s.contains("MATCH_MOVEMENT_TICK_SUBROUTINE")) return -11;
        if (s.contains("MATCH_PLAYER_MOVEMENT_RECORD_AND_POSITION_WRITER")) return -10;
        if (s.contains("MATCH_UPDATE_POST_HANDOFF_STAGE") ||
            s.contains("MATCH_UPDATE_PRE_HANDOFF_STAGE")) return -9;
        if (s.contains("CANDIDATE_STATE_UPDATE") ||
            s.contains("CANDIDATE_PHASE_STATUS") ||
            s.contains("CANDIDATE_POSITION") ||
            s.contains("MOVEMENT_DIRECTOR")) return 0;
        if (s.contains("PI_BEHAVIOR_CANDIDATE_AGGREGATOR") ||
            s.contains("ROLE_PI_COMMON_VALIDATOR") ||
            s.contains("HALF_BACK_DROPPING_DM_GATE") ||
            s.contains("TAKE_FEWER_RISKS_STOPPER_GATE") ||
            s.contains("CROSSING_PI_SPATIAL_GATE") ||
            s.contains("ROLE_DUTY_PI_POSITION_GATE") ||
            s.contains("PI_TRIGGER_PHASE_TARGET_GATE")) return 0;

        // First inspect the compact role/duty identifiers used directly by
        // decision predicates; these are more specific than raw config records.
        if (s.contains("MATCH_PLAYER_FIELD_22D8") ||
            s.contains("MATCH_PLAYER_FIELD_22DC") ||
            s.contains("MATCH_PLAYER_FIELD_22E0") ||
            s.contains("MATCH_PLAYER_FIELD_22E4")) return 0;

        if (s.contains("MATCH_PLAYER_FIELD_1300") ||
            s.contains("MATCH_PLAYER_FIELD_12B8") ||
            s.contains("MATCH_PLAYER_FIELD_13D8") ||
            s.contains("MATCH_PLAYER_FIELD_1390")) return 1;

        if (s.contains("MATCH_PLAYER_FIELD_23F1")) return 2;

        if (s.contains("MATCH_PLAYER_FIELD_1278") ||
            s.contains("MATCH_PLAYER_FIELD_1350") ||
            s.contains("MATCH_PLAYER_FIELD_12C0") ||
            s.contains("MATCH_PLAYER_FIELD_1398")) return 3;

        if (s.contains("TEAM_OOP_FIELD") ||
            s.contains("MATCH_PLAYER_FIELD_1938") ||
            s.contains("MATCH_PLAYER_FIELD_1978") ||
            s.contains("MATCH_PLAYER_FIELD_1C58") ||
            s.contains("MATCH_PLAYER_FIELD_1C98") ||
            s.contains("MATCH_PLAYER_FIELD_1FBC")) return 4;

        if (s.contains("MATCH_PLAYER_FIELD_23EF")) return 0;

        if (s.contains("MATCH_PLAYER_FIELD_23CD") ||
            s.contains("MATCH_PLAYER_FIELD_23CF") ||
            s.contains("MATCH_PLAYER_FIELD_23A0") ||
            s.contains("MATCH_PLAYER_FIELD_23C7") ||
            s.contains("MATCH_PLAYER_FIELD_23D0") ||
            s.contains("MATCH_PLAYER_FIELD_23D1") ||
            s.contains("MATCH_PLAYER_FIELD_23E0") ||
            s.contains("MATCH_PLAYER_FIELD_1925") ||
            s.contains("MATCH_PLAYER_FIELD_16E0")) return 5;

        if(s.contains("MATCH_DECISION_PROVIDER")) return 0;
        if(s.contains("MATCH_MANAGER_TACTICAL_INPUT") ||
           s.contains("MATCH_MANAGER_ADDITIONAL_TACTICAL_INPUT") ||
           s.contains("MATCH_PLAYER_INPUT") || s.contains("MATCH_INPUT_BASIC")) return 1;
        if(s.contains("MATCH_PLAYING_DATA") || s.endsWith("::MATCH")) return 2;
        if(s.contains("MATCH_PRESSING_FACTORY") || s.contains("MATCH_PRESSING_MANAGER")) return 3;
        if(s.contains("MATCH_OOP_SCORING_PROVIDER") || s.contains("OOP_ATTRIBUTE") ||
           s.contains("PITCH_PROXIMITY_SCORE") || s.contains("DYNAMIC_POSITION_SCORES")) return 4;
        if(s.contains("MATCH_WEIGHTS_PROVIDER")) return 5;
        if(s.contains("TACTICS_MANAGER") || s.contains("TACTIC_INFO") ||
           s.contains("TACTIC_LOADER") || s.contains("TACTICAL_ROLE") ||
           s.contains("PLAYER_INSTRUCTIONS_MANAGER")) return 6;
        if(s.contains("TACTIC_CHANGE") || s.contains("POSITION_PACKET")) return 7;
        return 9;
    }
    private String safe(String s) {
        String x=s.replaceAll("[^A-Za-z0-9_$]","_");
        return x.length()>100?x.substring(0,100):x;
    }

    private Function analyze(Caller caller, PrintWriter summary, PrintWriter asm,
                             DecompInterface decomp, PrintWriter dec) throws Exception {
        Address entry=currentProgram.getImageBase().add(caller.start);
        Address end=currentProgram.getImageBase().add(caller.end-1);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute() || !entry.getAddressSpace().equals(end.getAddressSpace())) {
            summary.println("SKIP_RANGE\t"+entry+"\t"+end);
            return null;
        }
        if(end.compareTo(block.getEnd())>0) end=block.getEnd();
        if(caller.end-caller.start>MAX_BODY_BYTES) {
            summary.println("SKIP_OVERSIZE\t"+entry+"\tbytes="+(caller.end-caller.start));
            return null;
        }

        Function f=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(f!=null && f.getBody().getNumAddresses()>1) {
            summary.println("REUSE\t"+entry+"\t"+f.getName()+
                "\tbytes="+f.getBody().getNumAddresses());
        } else {
            if(f!=null) currentProgram.getFunctionManager().removeFunction(entry);
            DisassembleCommand cmd=new DisassembleCommand(entry,new AddressSet(entry,end),true);
            boolean ok=cmd.applyTo(currentProgram,monitor);
            AddressSetView decoded=cmd.getDisassembledAddressSet();
            AddressSet body=new AddressSet();
            InstructionIterator it=currentProgram.getListing().getInstructions(decoded,true);
            int insCount=0;
            while(it.hasNext()) {
                Instruction ins=it.next();
                body.add(ins.getMinAddress(),ins.getMaxAddress());
                insCount++;
            }
            if(!body.contains(entry) || body.getNumAddresses()<5) {
                summary.println("DECODE_FAILED\t"+entry+"\tok="+ok+
                    "\tbytes="+body.getNumAddresses()+"\t"+cmd.getStatusMsg());
                return null;
            }
            java.util.Iterator<Function> overlaps =
                currentProgram.getFunctionManager().getFunctionsOverlapping(body);
            List<Function> other=new ArrayList<>();
            while(overlaps.hasNext()) {
                Function overlap=overlaps.next();
                if(!overlap.getEntryPoint().equals(entry)) other.add(overlap);
            }
            for(Function overlap:other) body.delete(overlap.getBody());
            if(!body.contains(entry)) return null;
            f=currentProgram.getFunctionManager().createFunction(
                "RTTI_CALLER_"+Long.toHexString(caller.start),entry,body,SourceType.ANALYSIS);
            if(f==null) return null;
            summary.println("CREATED\t"+entry+"\tbytes="+body.getNumAddresses()+
                "\tinstructions="+insCount);
        }

        summary.println("TARGETS\t"+entry+"\t"+String.join(" | ",caller.targets));
        asm.println("\n===== "+entry+" "+f.getName()+" TARGETS="+
            String.join(" | ",caller.targets)+" =====");
        InstructionIterator it=currentProgram.getListing().getInstructions(f.getBody(),true);
        int n=0;
        while(it.hasNext()&&n<2500) {
            Instruction ins=it.next();
            asm.println(ins.getAddress()+"\t"+ins);
            n++;
        }

        dec.println("\n// ===== "+entry+" "+f.getName()+
            " TARGETS="+String.join(" | ",caller.targets)+" =====");
        if(f.getBody().getNumAddresses()>MAX_BODY_BYTES) {
            dec.println("// SKIPPED_OVERSIZE");
        } else {
            long bytes=f.getBody().getNumAddresses();
            int timeout=bytes>0x7000?60:(bytes>0x2500?35:20);
            DecompileResults result=decomp.decompileFunction(f,timeout,monitor);
            if(result!=null&&result.decompileCompleted()&&result.getDecompiledFunction()!=null)
                dec.println(result.getDecompiledFunction().getC());
            else dec.println("// DECOMPILE_FAILED "+(result==null?"no result":result.getErrorMessage()));
        }
        return f;
    }

    @Override
    protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<2) {
            println("Usage: DecompileBallResultXrefFunctions.java <code-xrefs.tsv> <output-dir>");
            return;
        }
        File input=new File(args[0]);
        File out=new File(args[1]);
        out.mkdirs();

        Map<Long,Caller> callers=new LinkedHashMap<>();
        try(BufferedReader reader=new BufferedReader(new FileReader(input))) {
            String line=reader.readLine();
            while((line=reader.readLine())!=null) {
                String[] p=line.split("\t",-1);
                if(p.length<8 || p[5].isEmpty() || p[6].isEmpty()) continue;
                if(priority(p[3])>7) continue;
                try {
                    String s=p[5].replaceFirst("^(0x|0X)","");
                    String e=p[6].replaceFirst("^(0x|0X)","");
                    long start=Long.parseUnsignedLong(s,16);
                    long end=Long.parseUnsignedLong(e,16);
                    if(end<=start) continue;
                    Caller caller=callers.computeIfAbsent(start,k->new Caller());
                    caller.start=start;
                    caller.end=end;
                    caller.targets.add(p[3]);
                    caller.kinds.add(p[2]);
                } catch(Exception ignored) {}
            }
        }

        List<Caller> ordered=new ArrayList<>(callers.values());
        ordered.sort(Comparator.comparingInt((Caller c)->c.kinds.contains("TARGET_ENTRY")?-100:
            c.targets.stream().mapToInt(this::priority).min().orElse(9)).thenComparingLong(c->c.start));
        PrintWriter summary=new PrintWriter(new File(out,"native-rtti-caller-summary.txt"),"UTF-8");
        PrintWriter asm=new PrintWriter(new File(out,"native-rtti-caller-disassembly.txt"),"UTF-8");
        PrintWriter dec=new PrintWriter(new File(out,"native-rtti-caller-decompilations.txt"),"UTF-8");
        PrintWriter refs=new PrintWriter(new File(out,"native-rtti-caller-xrefs.txt"),"UTF-8");
        summary.println("PROGRAM="+currentProgram.getName());
        summary.println("INPUT_XREF_FILE="+input.getAbsolutePath());
        summary.println("UNIQUE_CALLER_FUNCTIONS="+ordered.size());
        DecompInterface decomp=new DecompInterface();
        decomp.openProgram(currentProgram);
        int analyzed=0;
        for(Caller caller:ordered) {
            if(monitor.isCancelled()||analyzed>=MAX_FUNCTIONS) break;
            Function f=analyze(caller,summary,asm,decomp,dec);
            if(f!=null) analyzed++;
        }
        summary.println("ANALYZED_CALLER_FUNCTIONS="+analyzed);
        // Emit one-hop callers/callees for this prioritized consumer set.
        for (Caller caller : ordered) {
            Function f=currentProgram.getFunctionManager().getFunctionAt(
                currentProgram.getImageBase().add(caller.start));
            if (f==null) continue;
            Set<Long> callees=new LinkedHashSet<>();
            InstructionIterator insIt=currentProgram.getListing().getInstructions(f.getBody(),true);
            while(insIt.hasNext()) {
                Instruction ins=insIt.next();
                for(Reference ref:currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                    if(ref.getReferenceType().isCall()) {
                        try {
                            long rva=ref.getToAddress().subtract(currentProgram.getImageBase());
                            if(rva>=0) callees.add(rva);
                        } catch(Exception ignored) {}
                    }
                }
            }
            for(Long rva:callees) {
                refs.println("OUTGOING_CALL\tCALLER=0x"+Long.toHexString(caller.start)+
                    "\tTARGET_RVA=0x"+Long.toHexString(rva));
            }
            ghidra.program.model.symbol.ReferenceIterator incoming =
                currentProgram.getReferenceManager().getReferencesTo(f.getEntryPoint());
            int inCount=0;
            while(incoming.hasNext() && inCount<80) {
                ghidra.program.model.symbol.Reference ref=incoming.next();
                if(!ref.getReferenceType().isCall()) continue;
                Function parent=currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                refs.println("INCOMING_CALL\tTARGET_RVA=0x"+Long.toHexString(caller.start)+
                    "\tFROM="+ref.getFromAddress()+
                    "\tCALLER="+(parent==null?"<unknown>":parent.getEntryPoint()+" "+parent.getName()));
                inCount++;
            }
        }
        dec.println("\n// ANALYZED_CALLER_FUNCTIONS="+analyzed);
        decomp.dispose();
        summary.close();asm.close();dec.close();refs.close();
    }
}
