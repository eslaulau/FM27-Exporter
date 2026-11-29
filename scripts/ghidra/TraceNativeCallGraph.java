// Export direct caller/callee relationships for a small set of native functions.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.listing.InstructionIterator;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.ReferenceIterator;

public class TraceNativeCallGraph extends ghidra.app.script.GhidraScript {
    private String safe(String value) {
        return value == null ? "" : value.replace("\t", " ").replace("\n", " ");
    }

    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 2) {
            println("Usage: TraceNativeCallGraph.java <output.tsv> <VA> [VA ...]");
            return;
        }

        File output = new File(args[0]);
        File parent = output.getParentFile();
        if (parent != null) parent.mkdirs();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("direction\tseed_va\tfunction_entry\tfunction_name\tcallsite\ttarget_va\ttarget_name\n");

            for (int i = 1; i < args.length; i++) {
                monitor.checkCancelled();
                Address seed = toAddr(Long.decode(args[i]));
                Function function = currentProgram.getFunctionManager().getFunctionAt(seed);
                if (function == null) function = currentProgram.getFunctionManager().getFunctionContaining(seed);
                if (function == null) {
                    writer.write("NOT_FOUND\t" + seed + "\t\t\t\t\t\n");
                    continue;
                }

                // Direct callers of this function.
                ReferenceIterator incoming = currentProgram.getReferenceManager().getReferencesTo(function.getEntryPoint());
                while (incoming.hasNext()) {
                    Reference ref = incoming.next();
                    if (!ref.getReferenceType().isCall()) continue;
                    Function caller = currentProgram.getFunctionManager().getFunctionContaining(ref.getFromAddress());
                    writer.write("IN_CALL\t" + seed + "\t" +
                        (caller == null ? "" : caller.getEntryPoint().toString()) + "\t" +
                        (caller == null ? "" : safe(caller.getName())) + "\t" +
                        ref.getFromAddress() + "\t" + function.getEntryPoint() + "\t" +
                        safe(function.getName()) + "\n");
                }

                // Direct callees referenced by instructions inside this function.
                InstructionIterator instructions = currentProgram.getListing().getInstructions(function.getBody(), true);
                while (instructions.hasNext()) {
                    Instruction instruction = instructions.next();
                    for (Reference ref : instruction.getReferencesFrom()) {
                        if (!ref.getReferenceType().isCall()) continue;
                        Function callee = currentProgram.getFunctionManager().getFunctionAt(ref.getToAddress());
                        if (callee == null) callee = currentProgram.getFunctionManager().getFunctionContaining(ref.getToAddress());
                        writer.write("OUT_CALL\t" + seed + "\t" + function.getEntryPoint() + "\t" +
                            safe(function.getName()) + "\t" + instruction.getAddress() + "\t" +
                            ref.getToAddress() + "\t" + (callee == null ? "" : safe(callee.getName())) + "\n");
                    }
                }
                writer.flush();
                println("CALLGRAPH_EXPORTED " + function.getEntryPoint() + " " + function.getName());
            }
        }
    }
}