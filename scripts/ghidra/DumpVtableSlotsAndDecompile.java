// Dump vtable slot pointers and decompile the pointed-to methods.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;

public class DumpVtableSlotsAndDecompile extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 3) {
            println("Usage: DumpVtableSlotsAndDecompile.java <output.txt> <vtableVA> <slotOffset> [slotOffset ...]");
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

        Address vtable = toAddr(Long.decode(args[1]));
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("PROGRAM=" + currentProgram.getName() + "\n");
            writer.write("IMAGE_BASE=" + currentProgram.getImageBase() + "\n");
            writer.write("VTABLE=" + vtable + "\n");
            for (int i = 2; i < args.length; i++) {
                monitor.checkCancelled();
                long slotOffset = Long.decode(args[i]);
                Address slotAddress = vtable.add(slotOffset);
                long rawTarget;
                try {
                    rawTarget = currentProgram.getMemory().getLong(slotAddress);
                } catch (Exception e) {
                    writer.write("\n// SLOT_OFFSET=" + args[i] + " ADDRESS=" + slotAddress + "\nREAD_FAILED=" + e + "\n");
                    continue;
                }
                Address target = toAddr(rawTarget);
                writer.write("\n// SLOT_OFFSET=" + args[i] + " SLOT_ADDRESS=" + slotAddress + " TARGET=" + target + "\n");
                println("VTABLE_SLOT " + slotAddress + " -> " + target);
                Function function = currentProgram.getFunctionManager().getFunctionAt(target);
                if (function == null) function = currentProgram.getFunctionManager().getFunctionContaining(target);
                if (function == null) {
                    try {
                        disassemble(target);
                        function = createFunction(target, null);
                    } catch (Exception e) {
                        writer.write("FUNCTION_CREATE_FAILED=" + e + "\n");
                        continue;
                    }
                }
                if (function == null) {
                    writer.write("FUNCTION_NOT_FOUND_AFTER_CREATE\n");
                    continue;
                }
                writer.write("ENTRY=" + function.getEntryPoint() + "\nNAME=" + function.getName() + "\nBODY_BYTES=" + function.getBody().getNumAddresses() + "\n");
                DecompileResults result = decompiler.decompileFunction(function, 120, monitor);
                if (result == null || !result.decompileCompleted() || result.getDecompiledFunction() == null) {
                    String error = result == null ? "null result" : result.getErrorMessage();
                    writer.write("DECOMPILE_FAILED=" + error + "\n");
                    println("DECOMPILE_FAILED " + target + " " + error);
                    continue;
                }
                writer.write(result.getDecompiledFunction().getC() + "\n");
                writer.flush();
                println("DECOMPILED_VTABLE_TARGET " + target + " " + function.getName());
            }
        } finally {
            decompiler.dispose();
        }
    }
}
