// Targeted decompilation of native movement/position commit candidates.
// Run against the FM27 27.1.1+2511875 game_plugin.dll image.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;

public class DecompileNativeFunctionSeeds extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 2) {
            println("Usage: DecompileNativeFunctionSeeds.java <output.txt> <VA> [VA ...]");
            return;
        }

        File output = new File(args[0]);
        File parent = output.getParentFile();
        if (parent != null) parent.mkdirs();

        DecompInterface decompiler = new DecompInterface();
        decompiler.toggleCCode(true);
        decompiler.toggleSyntaxTree(false);
        decompiler.setSimplificationStyle("decompile");
        if (!decompiler.openProgram(currentProgram)) {
            throw new IOException("Unable to open current program in decompiler");
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("PROGRAM=" + currentProgram.getName() + "\n");
            writer.write("IMAGE_BASE=" + currentProgram.getImageBase() + "\n");
            writer.write("FUNCTION_SEEDS=" + (args.length - 1) + "\n\n");

            for (int i = 1; i < args.length; i++) {
                monitor.checkCancelled();
                long raw = Long.decode(args[i]);
                Address address = toAddr(raw);
                Function function = currentProgram.getFunctionManager().getFunctionAt(address);
                if (function == null) {
                    function = currentProgram.getFunctionManager().getFunctionContaining(address);
                }

                writer.write("\n// ===== REQUESTED_VA=" + address + " =====\n");
                if (function == null) {
                    writer.write("FUNCTION_NOT_FOUND\n");
                    println("FUNCTION_NOT_FOUND " + address);
                    continue;
                }

                writer.write("ENTRY=" + function.getEntryPoint() + "\n");
                writer.write("NAME=" + function.getName() + "\n");
                writer.write("BODY_BYTES=" + function.getBody().getNumAddresses() + "\n");
                DecompileResults result = decompiler.decompileFunction(function, 120, monitor);
                if (result == null || !result.decompileCompleted() || result.getDecompiledFunction() == null) {
                    String error = result == null ? "null result" : result.getErrorMessage();
                    writer.write("DECOMPILE_FAILED=" + error + "\n");
                    println("DECOMPILE_FAILED " + address + " " + error);
                    continue;
                }
                writer.write(result.getDecompiledFunction().getC());
                writer.write("\n");
                writer.flush();
                println("DECOMPILED " + address + " -> " + function.getEntryPoint() + " " + function.getName());
            }
        } finally {
            decompiler.dispose();
        }
    }
}
