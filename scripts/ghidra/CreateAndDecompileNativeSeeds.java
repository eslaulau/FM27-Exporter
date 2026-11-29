// Create/decompile exact native function seeds, including functions Ghidra did not auto-identify.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;

public class CreateAndDecompileNativeSeeds extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 2) {
            println("Usage: CreateAndDecompileNativeSeeds.java <output.txt> <VA> [VA ...]");
            return;
        }
        File output = new File(args[0]);
        File parent = output.getParentFile();
        if (parent != null) parent.mkdirs();

        DecompInterface decompiler = new DecompInterface();
        decompiler.toggleCCode(true);
        decompiler.toggleSyntaxTree(false);
        decompiler.setSimplificationStyle("decompile");
        if (!decompiler.openProgram(currentProgram)) throw new IOException("Unable to open program");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("PROGRAM=" + currentProgram.getName() + "\n");
            writer.write("IMAGE_BASE=" + currentProgram.getImageBase() + "\n");
            writer.write("FUNCTION_SEEDS=" + (args.length - 1) + "\n");
            for (int i = 1; i < args.length; i++) {
                monitor.checkCancelled();
                Address address = toAddr(Long.decode(args[i]));
                Function function = currentProgram.getFunctionManager().getFunctionAt(address);
                if (function == null) function = currentProgram.getFunctionManager().getFunctionContaining(address);
                if (function == null) {
                    try {
                        disassemble(address);
                        function = createFunction(address, null);
                    } catch (Exception e) {
                        writer.write("\n// ===== REQUESTED_VA=" + address + " =====\nFUNCTION_CREATE_FAILED=" + e + "\n");
                        println("FUNCTION_CREATE_FAILED " + address + " " + e);
                        continue;
                    }
                }
                writer.write("\n// ===== REQUESTED_VA=" + address + " =====\n");
                if (function == null) {
                    writer.write("FUNCTION_NOT_FOUND_AFTER_CREATE\n");
                    println("FUNCTION_NOT_FOUND_AFTER_CREATE " + address);
                    continue;
                }
                writer.write("ENTRY=" + function.getEntryPoint() + "\nNAME=" + function.getName() + "\nBODY_BYTES=" + function.getBody().getNumAddresses() + "\n");
                DecompileResults result = decompiler.decompileFunction(function, 120, monitor);
                if (result == null || !result.decompileCompleted() || result.getDecompiledFunction() == null) {
                    String error = result == null ? "null result" : result.getErrorMessage();
                    writer.write("DECOMPILE_FAILED=" + error + "\n");
                    println("DECOMPILE_FAILED " + address + " " + error);
                    continue;
                }
                writer.write(result.getDecompiledFunction().getC() + "\n");
                writer.flush();
                println("DECOMPILED " + address + " -> " + function.getEntryPoint() + " " + function.getName());
            }
        } finally {
            decompiler.dispose();
        }
    }
}