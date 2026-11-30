// Decompile exact native function seeds using PE .pdata runtime-function boundaries.
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import ghidra.app.cmd.disassemble.DisassembleCommand;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.program.model.address.Address;
import ghidra.program.model.address.AddressSet;
import ghidra.program.model.listing.Function;
import ghidra.program.model.symbol.SourceType;

public class CreateAndDecompileNativeSeedsWithRanges extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 3) {
            println("Usage: CreateAndDecompileNativeSeedsWithRanges.java <ranges.tsv> <output.txt> <VA> [VA ...]");
            return;
        }

        Map<Long, Long> ranges = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(args[0]))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) { header = false; continue; }
                String[] cols = line.split("\\t");
                if (cols.length < 2) continue;
                ranges.put(Long.decode(cols[0]), Long.decode(cols[1]));
            }
        }

        File output = new File(args[1]);
        File parent = output.getParentFile();
        if (parent != null) parent.mkdirs();

        DecompInterface decompiler = new DecompInterface();
        decompiler.toggleCCode(true);
        decompiler.toggleSyntaxTree(false);
        decompiler.setSimplificationStyle("decompile");
        if (!decompiler.openProgram(currentProgram)) throw new IOException("Unable to open program");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("PROGRAM=" + currentProgram.getName() + "\\n");
            writer.write("IMAGE_BASE=" + currentProgram.getImageBase() + "\\n");
            writer.write("FUNCTION_SEEDS=" + (args.length - 2) + "\\n");
            for (int i = 2; i < args.length; i++) {
                monitor.checkCancelled();
                long requested = Long.decode(args[i]);
                Long endExclusive = ranges.get(requested);
                Address start = toAddr(requested);
                writer.write("\\n// ===== REQUESTED_VA=" + start + " =====\\n");
                if (endExclusive == null || endExclusive <= requested) {
                    writer.write("RUNTIME_RANGE_NOT_FOUND\\n");
                    println("RUNTIME_RANGE_NOT_FOUND " + start);
                    continue;
                }

                Address end = toAddr(endExclusive - 1);
                AddressSet body = new AddressSet(start, end);
                DisassembleCommand disassemble = new DisassembleCommand(start, body, true);
                boolean disassembled = disassemble.applyTo(currentProgram, monitor);
                writer.write("RUNTIME_RANGE=[ " + start + ", " + toAddr(endExclusive) + " )\\n");
                writer.write("DISASSEMBLE_APPLIED=" + disassembled + "\\n");

                Function function = currentProgram.getFunctionManager().getFunctionAt(start);
                if (function == null) {
                    try {
                        function = currentProgram.getFunctionManager().createFunction(
                            null, start, body, SourceType.ANALYSIS);
                    } catch (Exception e) {
                        writer.write("FUNCTION_CREATE_FAILED=" + e + "\\n");
                        println("FUNCTION_CREATE_FAILED " + start + " " + e);
                        continue;
                    }
                    if (function == null) {
                        writer.write("FUNCTION_CREATE_RETURNED_NULL\\n");
                        println("FUNCTION_CREATE_RETURNED_NULL " + start);
                        continue;
                    }
                } else if (!function.getEntryPoint().equals(start)) {
                    writer.write("ENTRY_MISMATCH=" + function.getEntryPoint() + "\\n");
                    println("ENTRY_MISMATCH " + start + " -> " + function.getEntryPoint());
                    continue;
                } else {
                    try {
                        function.setBody(body);
                    } catch (Exception e) {
                        writer.write("FUNCTION_BODY_SET_FAILED=" + e + "\\n");
                        println("FUNCTION_BODY_SET_FAILED " + start + " " + e);
                        continue;
                    }
                }

                long expectedBytes = endExclusive - requested;
                long actualBytes = function.getBody().getNumAddresses();
                writer.write("ENTRY=" + function.getEntryPoint() + "\\n");
                writer.write("BODY_START=" + function.getBody().getMinAddress() + "\\n");
                writer.write("BODY_END_INCLUSIVE=" + function.getBody().getMaxAddress() + "\\n");
                writer.write("BODY_BYTES=" + actualBytes + "\\n");
                writer.write("EXPECTED_BODY_BYTES=" + expectedBytes + "\\n");
                if (actualBytes != expectedBytes) {
                    writer.write("BODY_SIZE_MISMATCH\\n");
                    println("BODY_SIZE_MISMATCH " + start + " expected=" + expectedBytes + " actual=" + actualBytes);
                    continue;
                }

                DecompileResults result = decompiler.decompileFunction(function, 120, monitor);
                if (result == null || !result.decompileCompleted() || result.getDecompiledFunction() == null) {
                    String error = result == null ? "null result" : result.getErrorMessage();
                    writer.write("DECOMPILE_FAILED=" + error + "\\n");
                    println("DECOMPILE_FAILED " + start + " " + error);
                    continue;
                }
                writer.write(result.getDecompiledFunction().getC() + "\\n");
                writer.flush();
                println("DECOMPILED " + start + " body_bytes=" + actualBytes + " " + function.getName());
            }
        } finally {
            decompiler.dispose();
        }
    }
}
