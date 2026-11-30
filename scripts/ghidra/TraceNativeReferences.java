// Trace Ghidra references to exact native addresses and report owning functions.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.FunctionManager;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.listing.InstructionIterator;
import ghidra.program.model.address.AddressSet;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.ReferenceIterator;

public class TraceNativeReferences extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 2) {
            println("Usage: TraceNativeReferences.java <output.txt> <VA> [VA ...]");
            return;
        }
        File output = new File(args[0]);
        File parent = output.getParentFile();
        if (parent != null) parent.mkdirs();
        FunctionManager fm = currentProgram.getFunctionManager();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("PROGRAM=" + currentProgram.getName() + "\n");
            writer.write("IMAGE_BASE=" + currentProgram.getImageBase() + "\n");
            for (int i = 1; i < args.length; i++) {
                monitor.checkCancelled();
                Address target = toAddr(Long.decode(args[i]));
                writer.write("\nTARGET=" + target + "\n");
                Address memoryStart = target.subtract(0x10);
                byte[] memoryBytes = new byte[0x40];
                try {
                    currentProgram.getMemory().getBytes(memoryStart, memoryBytes);
                    StringBuilder hex = new StringBuilder();
                    for (byte value : memoryBytes) hex.append(String.format("%02x", value & 0xff));
                    writer.write("MEMORY_40B_FROM_MINUS_10=" + hex.toString() + "\n");
                } catch (Exception ignored) {
                    writer.write("MEMORY_DUMP_UNAVAILABLE\n");
                }
                Function targetFunction = fm.getFunctionAt(target);
                writer.write("TARGET_FUNCTION=" +
                    (targetFunction == null ? "none" : targetFunction.getName() +
                     " [" + targetFunction.getBody().getMinAddress() + "," +
                     targetFunction.getBody().getMaxAddress().add(1) + ")") + "\n");
                ReferenceIterator refs = currentProgram.getReferenceManager().getReferencesTo(target);
                int count = 0;
                while (refs.hasNext()) {
                    Reference ref = refs.next();
                    Address from = ref.getFromAddress();
                    Function owner = fm.getFunctionContaining(from);
                    writer.write("REF from=" + from +
                        " type=" + ref.getReferenceType() +
                        " operand=" + ref.getOperandIndex() +
                        " owner=" + (owner == null ? "none" : owner.getName() +
                            " entry=" + owner.getEntryPoint()) + "\n");
                    Address windowStart = from.subtract(0x90);
                    Address windowEnd = from.add(0x20);
                    InstructionIterator instructions = currentProgram.getListing().getInstructions(
                        new AddressSet(windowStart, windowEnd), true);
                    while (instructions.hasNext()) {
                        Instruction instruction = instructions.next();
                        writer.write("  INS " + instruction.getAddress() + " " + instruction + "\n");
                    }
                    count++;
                }
                writer.write("REF_COUNT=" + count + "\n");
                println("REFERENCE_TRACE " + target + " refs=" + count);
            }
        }
    }
}
