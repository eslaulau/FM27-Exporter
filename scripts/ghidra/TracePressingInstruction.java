// Focused trace for one FM27 tactical parameter:
// PI "Pressing" options 29 (More Often) / 30 (Less Often), OOP category 11.
// Only inspect the known phase-aware pressing evaluator and its already identified
// candidate orchestration functions. This is not a general movement/space scan.
import java.io.File;
import java.io.PrintWriter;
import java.util.ArrayList;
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
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.listing.InstructionIterator;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.ReferenceIterator;
import ghidra.program.model.symbol.RefType;
import ghidra.program.model.symbol.SourceType;

public class TracePressingInstruction extends GhidraScript {
    private static final long WINDOW = 0x5000L;
    private static final long MAX_DECOMPILE = 0x20000L;
    private final Map<Long,String> targets = new LinkedHashMap<>();
    {
        targets.put(0x47fa990L, "PHASE_AWARE_PRESSING_EVALUATOR");
        // These are the previously identified tactical candidate orchestration
        // functions; they are included only to test a direct relationship to the
        // pressing evaluator, not as a broad movement-system exploration.
        targets.put(0x4856010L, "ROLE_PI_CANDIDATE_ORCHESTRATOR");
        targets.put(0x4865900L, "PHASE_CANDIDATE_PROCESSOR");
        targets.put(0x4873400L, "OOP_CANDIDATE_FILTER");
        targets.put(0x4874ac0L, "PHASE_CANDIDATE_PROCESSOR_CORE");
        targets.put(0x496f840L, "ROLE_PI_CANDIDATE_ARBITRATION_CORE");
    }

    private Function ensureFunction(long rva, String name, PrintWriter summary) throws Exception {
        Address entry = currentProgram.getImageBase().add(rva);
        MemoryBlock block = currentProgram.getMemory().getBlock(entry);
        if (block == null || !block.isExecute()) {
            summary.println("SKIP_NON_EXECUTABLE\t" + name + "\t" + entry);
            return null;
        }
        Function f = currentProgram.getFunctionManager().getFunctionAt(entry);
        if (f == null) f = currentProgram.getFunctionManager().getFunctionContaining(entry);
        if (f != null && f.getBody().getNumAddresses() > 1) return f;
        if (f != null) currentProgram.getFunctionManager().removeFunction(f.getEntryPoint());

        Address end = entry.add(WINDOW);
        if (end.compareTo(block.getEnd()) > 0) end = block.getEnd();
        DisassembleCommand cmd = new DisassembleCommand(entry, new AddressSet(entry, end), true);
        cmd.applyTo(currentProgram, monitor);
        AddressSet decoded = cmd.getDisassembledAddressSet();
        AddressSet body = new AddressSet();
        InstructionIterator it = currentProgram.getListing().getInstructions(decoded, true);
        while (it.hasNext()) {
            Instruction ins = it.next();
            body.add(ins.getMinAddress(), ins.getMaxAddress());
        }
        if (!body.contains(entry) || body.getNumAddresses() < 2) {
            summary.println("DECODE_TOO_SMALL\t" + name + "\t" + entry +
                "\tbytes=" + body.getNumAddresses() + "\tstatus=" + cmd.getStatusMsg());
            return null;
        }
        java.util.Iterator<Function> overlapping =
            currentProgram.getFunctionManager().getFunctionsOverlapping(body);
        List<Function> old = new ArrayList<>();
        while (overlapping.hasNext()) {
            Function other = overlapping.next();
            if (!other.getEntryPoint().equals(entry)) old.add(other);
        }
        for (Function other : old) body.delete(other.getBody());
        if (!body.contains(entry)) return null;
        return currentProgram.getFunctionManager().createFunction(
            name, entry, body, SourceType.ANALYSIS);
    }

    private void dumpFunction(Function f, String label, DecompInterface decomp,
                              PrintWriter summary, PrintWriter refs, PrintWriter asm,
                              PrintWriter dec, Set<Long> directCalls) throws Exception {
        if (f == null) return;
        summary.println("FUNCTION\t" + label + "\tVA=" + f.getEntryPoint() +
            "\tRVA=0x" + Long.toHexString(f.getEntryPoint().subtract(currentProgram.getImageBase())) +
            "\tBYTES=" + f.getBody().getNumAddresses());
        dec.println("\n// ===== " + f.getEntryPoint() + " " + label +
            " BODY_BYTES=" + f.getBody().getNumAddresses() + " =====");
        asm.println("\n===== " + f.getEntryPoint() + " " + label + " =====");
        InstructionIterator it = currentProgram.getListing().getInstructions(f.getBody(), true);
        int n = 0;
        while (it.hasNext() && n < 5000) {
            Instruction ins = it.next();
            asm.println(ins.getAddress() + "\t" + ins);
            for (Reference ref : currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                Address to = ref.getToAddress();
                if (ref.getReferenceType().isCall()) {
                    long rva = to.subtract(currentProgram.getImageBase());
                    directCalls.add(rva);
                    refs.println("CALL\tFROM=" + ins.getAddress() + "\tTO=" + to +
                        "\tRVA=0x" + Long.toHexString(rva));
                } else {
                    refs.println("REF\tFROM=" + ins.getAddress() + "\tTO=" + to +
                        "\tTYPE=" + ref.getReferenceType());
                }
            }
            n++;
        }
        if (f.getBody().getNumAddresses() > MAX_DECOMPILE) {
            dec.println("// SKIPPED_OVERSIZE");
            return;
        }
        DecompileResults result = decomp.decompileFunction(f, 45, monitor);
        if (result != null && result.decompileCompleted() && result.getDecompiledFunction() != null)
            dec.println(result.getDecompiledFunction().getC());
        else dec.println("// DECOMPILE_FAILED " +
            (result == null ? "no result" : result.getErrorMessage()));
    }

    @Override
    protected void run() throws Exception {
        String[] args = getScriptArgs();
        File outDir = new File(args.length > 0 ? args[0] : "analysis/pressing-pi");
        outDir.mkdirs();
        PrintWriter summary = new PrintWriter(new File(outDir, "pressing-pi-summary.txt"), "UTF-8");
        PrintWriter refs = new PrintWriter(new File(outDir, "pressing-pi-xrefs.txt"), "UTF-8");
        PrintWriter asm = new PrintWriter(new File(outDir, "pressing-pi-disassembly.txt"), "UTF-8");
        PrintWriter dec = new PrintWriter(new File(outDir, "pressing-pi-decompilations.txt"), "UTF-8");
        summary.println("PROGRAM=" + currentProgram.getName() +
            "\tIMAGE_BASE=" + currentProgram.getImageBase());
        summary.println("QUESTION=Does PI Pressing option 29/30 (OOP category 11) reach and alter 0x47FA990?");
        DecompInterface decomp = new DecompInterface();
        decomp.openProgram(currentProgram);
        Map<Long,Function> analyzed = new LinkedHashMap<>();
        Set<Long> directCalls = new LinkedHashSet<>();
        for (Map.Entry<Long,String> e : targets.entrySet()) {
            if (monitor.isCancelled()) break;
            Function f = ensureFunction(e.getKey(), e.getValue(), summary);
            if (f != null) {
                analyzed.put(e.getKey(), f);
                dumpFunction(f, e.getValue(), decomp, summary, refs, asm, dec, directCalls);
            }
        }
        long pressing = 0x47fa990L;
        for (Map.Entry<Long,Function> e : analyzed.entrySet()) {
            if (e.getKey() == pressing) continue;
            Function f = e.getValue();
            InstructionIterator it = currentProgram.getListing().getInstructions(f.getBody(), true);
            while (it.hasNext()) {
                Instruction ins = it.next();
                for (Reference ref : currentProgram.getReferenceManager().getReferencesFrom(ins.getAddress())) {
                    if (ref.getReferenceType().isCall() &&
                        ref.getToAddress().equals(currentProgram.getImageBase().add(pressing))) {
                        summary.println("DIRECT_CALL_TO_PRESSING_EVALUATOR\tCALLER=" +
                            f.getEntryPoint() + "\tAT=" + ins.getAddress());
                    }
                }
            }
        }
        Function evaluator = analyzed.get(pressing);
        if (evaluator != null) {
            ReferenceIterator incoming = currentProgram.getReferenceManager()
                .getReferencesTo(evaluator.getEntryPoint());
            int count = 0;
            while (incoming.hasNext() && count < 64) {
                Reference ref = incoming.next();
                if (!ref.getReferenceType().isCall()) continue;
                Function caller = currentProgram.getFunctionManager()
                    .getFunctionContaining(ref.getFromAddress());
                summary.println("INCOMING_CALL\tFROM=" + ref.getFromAddress() +
                    "\tCALLER=" + (caller == null ? "<unknown>" : caller.getEntryPoint() + " " + caller.getName()));
                if (caller != null && !analyzed.containsValue(caller) &&
                    caller.getBody().getNumAddresses() <= MAX_DECOMPILE) {
                    DecompileResults result = decomp.decompileFunction(caller, 30, monitor);
                    dec.println("\n// ===== INCOMING_CALLER " + caller.getEntryPoint() +
                        " " + caller.getName() + " =====");
                    if (result != null && result.decompileCompleted() && result.getDecompiledFunction() != null)
                        dec.println(result.getDecompiledFunction().getC());
                    else dec.println("// DECOMPILE_FAILED " +
                        (result == null ? "no result" : result.getErrorMessage()));
                }
                count++;
            }
            summary.println("INCOMING_CALLS_COUNT=" + count);
        }
        summary.println("ANALYZED_TARGETS=" + analyzed.size());
        summary.println("UNIQUE_DIRECT_CALL_TARGETS=" + directCalls.size());
        dec.close(); asm.close(); refs.close(); summary.close();
        decomp.dispose();
    }
}
