// Focused decompilation for FM27 goal/shot-zone decision path.
// Inputs: native-target-call-xrefs.tsv, output directory.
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
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.ReferenceIterator;
import ghidra.program.model.symbol.SourceType;

public class TraceGoalShotDecision extends GhidraScript {
    private static final long WINDOW = 0x18000L;
    private static final long MAX_BODY = 0x60000L;
    private static final int MAX_CALLERS = 60;
    private static final int MAX_CALLEES = 56;

    private final Map<Long,String> seeds = new LinkedHashMap<>();
    {
        seeds.put(0x15050L, "XG_SHOT_DATA_OBJECT_BUILDER");
        seeds.put(0x170a0L, "XG_SHOT_DATA_FEATURE_REGISTRY_DISPATCHER");
        seeds.put(0x80b40L, "MATCH_TYPED_XG_DATA_COLLECTION_INSERT");
        seeds.put(0x80320L, "MATCH_XG_SHOT_EVENT_AND_RECORD_SETUP");
        seeds.put(0x610a990L, "XG_SHOT_DATA_TO_PLAYER_ACTION_ADAPTER");
        seeds.put(0x47c9d50L, "XG_SHOT_DATA_TICK_COLLECTION_UPDATE");
        seeds.put(0x47cac90L, "XG_TICK_COLLECTION_PRE_UPDATE");
        seeds.put(0x47ca550L, "XG_TICK_COLLECTION_MAINTENANCE");
        seeds.put(0x47cfd80L, "XG_TICK_COLLECTION_PER_TICK_PROCESSOR");
        seeds.put(0x481a6a0L, "ADVANCED_SHOT_ZONE_SPATIAL_PROCESSOR");
        seeds.put(0x481fcc0L, "SHOT_ZONE_CANDIDATE_DECISION_HELPER");
        seeds.put(0x49534d0L, "SHOT_ZONE_CANDIDATE_VALIDATOR");
        seeds.put(0x4943510L, "PLAYER_BALL_FUTURE_SAMPLE_SPATIAL_PREDICATE");
        seeds.put(0x48b68d0L, "ROLE_DUTY_CANDIDATE_POSITION_BUILDER");
        seeds.put(0x4850710L, "PLAYER_ACTION_TABLE_ORCHESTRATOR");
        seeds.put(0x4863c40L, "MOVEMENT_ACTION_OUTPUT_DISPATCHER");
        seeds.put(0x4853d20L, "PLAYER_CANDIDATE_PIPELINE");
        seeds.put(0x47fd470L, "SHOT_ZONE_SECONDARY_PROCESSOR_CALLER");
        seeds.put(0x47c58c0L, "SHOT_ZONE_AND_XG_DATA_TICK_ORCHESTRATOR");
        seeds.put(0x15f3c0L, "SHOT_EVENT_ACTION_ORCHESTRATOR");
        seeds.put(0x1b6490L, "XG_SHOT_DATA_VTABLE_SLOT_0");
        seeds.put(0x28d6f60L, "XG_SHOT_DATA_VTABLE_SLOT_1");
        seeds.put(0x28d6fb0L, "XG_SHOT_DATA_VTABLE_SLOT_2");
        seeds.put(0x836550L, "XG_SHOT_DATA_COLLECTION_REMOVE");
        seeds.put(0x974b0L, "XG_SHOT_DATA_COLLECTION_CLEAR_TYPE");
        seeds.put(0x4c01760L, "XG_SHOT_DATA_OBJECT_CREATOR");
        seeds.put(0x1691c0L, "XG_SHOT_EVENT_PAYLOAD_DISPATCH");
        seeds.put(0x4c01a80L, "SHOT_EVENT_PLAYER_STATE_HELPER");
        seeds.put(0x4c01ac0L, "SHOT_EVENT_CONTEXT_HELPER");
        seeds.put(0x4c01b70L, "SHOT_ZONE_RESULT_BRANCH_HELPER");
        seeds.put(0x4c0e480L, "SHOT_ZONE_EVENT_DISPATCH_HELPER");
        seeds.put(0x137890L, "SPATIAL_ACTION_RECORD_BUILDER");
        seeds.put(0x1ae980L, "SPATIAL_CONTACT_EVENT_HELPER");
        seeds.put(0x128400L, "EXPECTED_GOALS_MODEL_VALIDATOR");
        seeds.put(0x4bf94c0L, "XG_MODEL_REGISTRY_INITIALIZER");
        seeds.put(0x4bf9590L, "XG_MODEL_REGISTRY_VALIDATOR_THUNK");
        seeds.put(0x4bfd4f0L, "XG_CATEGORY_COEFFICIENT_MAP_INSERT");
        seeds.put(0x4bfd670L, "XG_CATEGORY_FEATURE_MAP_INSERT");
        seeds.put(0x4bfd3c0L, "XG_CATEGORY_PARAMETER_MAP_INSERT");
        seeds.put(0x1699d0L, "SHOT_RESULT_THRESHOLD_HELPER");
    }

    private final Map<Long,Function> functions = new LinkedHashMap<>();
    private String safe(String n) {
        String s=n.replaceAll("[^A-Za-z0-9_$]","_");
        return s.length()>100?s.substring(0,100):s;
    }
    private long parseHex(String s) {
        String x=s.trim().toLowerCase();
        if (x.startsWith("0x")) x=x.substring(2);
        return Long.parseUnsignedLong(x,16);
    }
    private Function ensureFunction(long rva,String name,PrintWriter summary) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        MemoryBlock block=currentProgram.getMemory().getBlock(entry);
        if(block==null || !block.isExecute()) {
            summary.println("SKIP_NON_EXECUTABLE\t"+name+"\t"+entry); return null;
        }
        Function existing=currentProgram.getFunctionManager().getFunctionAt(entry);
        if(existing==null) {
            Function containing=currentProgram.getFunctionManager().getFunctionContaining(entry);
            if(containing!=null) {
                functions.put(rva,containing);
                summary.println("REUSE_CONTAINING\t"+name+"\tentry="+entry+"\tfunction="+containing.getEntryPoint());
                return containing;
            }
        }
        if(existing!=null && existing.getBody().getNumAddresses()>1) {
            functions.put(rva,existing); return existing;
        }
        if(existing!=null) currentProgram.getFunctionManager().removeFunction(entry);
        Address end=entry.add(WINDOW);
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
            summary.println("DECODE_TOO_SMALL\t"+name+"\t"+entry+"\t"+cmd.getStatusMsg());
            return null;
        }
        java.util.Iterator<Function> overlaps=currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        List<Function> old=new ArrayList<>();
        while(overlaps.hasNext()) {
            Function f=overlaps.next();
            if(!f.getEntryPoint().equals(entry)) old.add(f);
        }
        for(Function f:old) body.delete(f.getBody());
        if(!body.contains(entry)) return null;
        Function created=currentProgram.getFunctionManager().createFunction(safe(name),entry,body,SourceType.ANALYSIS);
        if(created!=null) functions.put(rva,created);
        else summary.println("CREATE_FUNCTION_FAILED\t"+name+"\t"+entry);
        return created;
    }
    private void dumpEntryBytes(long rva, PrintWriter out) throws Exception {
        Address entry=currentProgram.getImageBase().add(rva);
        byte[] bytes=new byte[16];
        int n=currentProgram.getMemory().getBytes(entry,bytes);
        StringBuilder hex=new StringBuilder();
        for(int i=0;i<n;i++) hex.append(String.format("%02X ",bytes[i]&0xff));
        out.println("\\nENTRY_RVA=0x"+Long.toHexString(rva)+" ADDRESS="+entry+" BYTES="+hex.toString().trim());
        Address cursor=entry;
        for(int i=0;i<8 && cursor!=null;i++) {
            Instruction ins=currentProgram.getListing().getInstructionAt(cursor);
            if(ins==null) {
                out.println("NO_INSTRUCTION_AT "+cursor);
                break;
            }
            StringBuilder flows=new StringBuilder();
            for(Address flow:ins.getFlows()) {
                if(flows.length()>0) flows.append(",");
                flows.append(flow);
            }
            out.println("INSN "+ins.getAddress()+" LEN="+ins.getLength()+" "+ins+" FLOW="+ins.getFlowType()+" -> "+flows);
            if(ins.getFlowType().isTerminal()) break;
            cursor=ins.getMaxAddress().add(1);
            if(cursor.subtract(entry)>=32) break;
        }
    }
    private int timeout(Function f) {
        long n=f.getBody().getNumAddresses();
        if(n>0x20000L) return 55;
        if(n>0x8000L) return 40;
        if(n>0x3000L) return 28;
        return 18;
    }
    private void decompile(Function f,DecompInterface decomp,PrintWriter out,String label) {
        out.println("\n// ===== "+f.getEntryPoint()+" "+label+" BODY_BYTES="+f.getBody().getNumAddresses()+" =====");
        if(f.getBody().getNumAddresses()>MAX_BODY) {
            out.println("// SKIPPED_OVERSIZE"); return;
        }
        DecompileResults r=decomp.decompileFunction(f,timeout(f),monitor);
        if(r!=null && r.decompileCompleted() && r.getDecompiledFunction()!=null)
            out.println(r.getDecompiledFunction().getC());
        else out.println("// DECOMPILE_FAILED "+(r==null?"no result":r.getErrorMessage()));
    }
    private Set<Long> dumpCalls(Function f,PrintWriter refs) {
        Set<Long> callees=new LinkedHashSet<>();
        InstructionIterator it=currentProgram.getListing().getInstructions(f.getBody(),true);
        while(it.hasNext()) {
            Instruction ins=it.next();
            for(Reference ref:currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                if(!ref.getReferenceType().isCall()) continue;
                long rva;
                try { rva=ref.getToAddress().subtract(currentProgram.getImageBase()); }
                catch(Exception ex) { continue; }
                refs.println("CALL\tFROM_RVA=0x"+Long.toHexString(ins.getAddress().subtract(currentProgram.getImageBase()))+
                    "\tTO_RVA=0x"+Long.toHexString(rva)+"\tFUNCTION="+f.getEntryPoint());
                if(rva>=0 && rva<=0xffffffffL) callees.add(rva);
            }
        }
        return callees;
    }
    @Override protected void run() throws Exception {
        String[] args=getScriptArgs();
        if(args.length<2) throw new IllegalArgumentException("args: xref-tsv output-directory");
        File xref=new File(args[0]);
        File outDir=new File(args[1]); outDir.mkdirs();
        PrintWriter summary=new PrintWriter(new File(outDir,"goal-shot-summary.txt"),"UTF-8");
        PrintWriter refs=new PrintWriter(new File(outDir,"goal-shot-xrefs.txt"),"UTF-8");
        PrintWriter decompOut=new PrintWriter(new File(outDir,"goal-shot-decompilations.txt"),"UTF-8");
        PrintWriter entryBytes=new PrintWriter(new File(outDir,"goal-shot-entry-bytes.txt"),"UTF-8");
        dumpEntryBytes(0x4bf9590L,entryBytes);
        dumpEntryBytes(0x1699d0L,entryBytes);

        Map<Long,Set<Long>> callersByTarget=new LinkedHashMap<>();
        Map<Long,String> callerLabels=new LinkedHashMap<>();
        try(BufferedReader br=new BufferedReader(new FileReader(xref))) {
            String line; boolean header=true;
            while((line=br.readLine())!=null) {
                if(header){header=false;continue;}
                String[] c=line.split("\\t",-1);
                if(c.length<7) continue;
                try {
                    long target=parseHex(c[1]);
                    if(!seeds.containsKey(target)) continue;
                    long caller=parseHex(c[5]);
                    callersByTarget.computeIfAbsent(target,k->new LinkedHashSet<>()).add(caller);
                    callerLabels.put(caller,"CALLER_OF_"+seeds.get(target));
                } catch(Exception ignored) {}
            }
        }

        DecompInterface decomp=new DecompInterface();
        decomp.toggleCCode(true); decomp.toggleSyntaxTree(true);
        decomp.setSimplificationStyle("decompile");
        decomp.openProgram(currentProgram);

        Map<Long,Function> seedFunctions=new LinkedHashMap<>();
        for(Map.Entry<Long,String> e:seeds.entrySet()) {
            Function f=ensureFunction(e.getKey(),e.getValue(),summary);
            if(f!=null) {
                seedFunctions.put(e.getKey(),f);
                decompile(f,decomp,decompOut,e.getValue());
                dumpCalls(f,refs);
            }
        }

        // Prioritize shot-zone predicate callers, then other attack/movement callers.
        Set<Long> callerRvas=new LinkedHashSet<>();
        for(long target:new long[]{0x170a0L,0x80b40L,0x15050L,0x80320L,0x610a990L,0x47c9d50L,0x47cac90L,0x47ca550L,0x47cfd80L,0x1b6490L,0x28d6f60L,0x28d6fb0L,0x836550L,0x974b0L,0x4c01760L,0x481a6a0L,0x481fcc0L,0x49534d0L,0x4c01b70L,0x4c0e480L,0x4943510L,0x48b68d0L,0x4863c40L,0x4850710L,0x4853d20L}) {
            Set<Long> set=callersByTarget.get(target);
            if(set!=null) for(long r:set) callerRvas.add(r);
        }
        int callerCount=0;
        for(long rva:callerRvas) {
            if(callerCount++>=MAX_CALLERS) break;
            if(seedFunctions.containsKey(rva)) continue;
            String label=callerLabels.getOrDefault(rva,"GOAL_SHOT_CALLER");
            Function f=ensureFunction(rva,label,summary);
            if(f!=null) {
                decompile(f,decomp,decompOut,label);
                dumpCalls(f,refs);
            }
        }

        // Decompile direct callees of the three central target functions.
        Set<Long> calleeRvas=new LinkedHashSet<>();
        for(long target:new long[]{0x15050L,0x170a0L,0x80b40L,0x80320L,0x610a990L,0x47c9d50L,0x47cac90L,0x47ca550L,0x47cfd80L,0x481a6a0L,0x481fcc0L,0x49534d0L,0x4943510L,0x48b68d0L,0x4c01760L,0x15f3c0L,0x1691c0L}) {
            Function f=seedFunctions.get(target);
            if(f!=null) calleeRvas.addAll(dumpCalls(f,refs));
        }
        int calleeCount=0;
        for(long rva:calleeRvas) {
            if(calleeCount++>=MAX_CALLEES) break;
            if(seedFunctions.containsKey(rva) || callerRvas.contains(rva)) continue;
            Function f=ensureFunction(rva,"GOAL_SHOT_DIRECT_CALLEE_"+Long.toHexString(rva),summary);
            if(f!=null) decompile(f,decomp,decompOut,"DIRECT_CALLEE_"+Long.toHexString(rva));
        }
        summary.println("SEEDS_DECOMPILED="+seedFunctions.size());
        summary.println("INCOMING_CALLERS_CONSIDERED="+Math.min(callerCount,MAX_CALLERS));
        summary.println("DIRECT_CALLEES_CONSIDERED="+Math.min(calleeCount,MAX_CALLEES));
        decomp.dispose();
        summary.close(); refs.close(); decompOut.close(); entryBytes.close();
    }
}
