// Find references to exact native entry points, then decompile containing functions.
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.util.LinkedHashSet;
import java.util.Set;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.ReferenceIterator;

public class FindFunctionXrefsAndDecompile extends ghidra.app.script.GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 3) {
            println("Usage: FindFunctionXrefsAndDecompile.java <xref.tsv> <decomp.txt> <VA> [VA ...]");
            return;
        }
        File xrefFile = new File(args[0]);
        File decompFile = new File(args[1]);
        if (xrefFile.getParentFile() != null) xrefFile.getParentFile().mkdirs();
        if (decompFile.getParentFile() != null) decompFile.getParentFile().mkdirs();

        Set<Address> functionSeeds = new LinkedHashSet<>();
        DecompInterface decompiler = new DecompInterface();
        decompiler.toggleCCode(true);
        decompiler.toggleSyntaxTree(false);
        decompiler.setSimplificationStyle("decompile");
        if (!decompiler.openProgram(currentProgram)) throw new Exception("Unable to open program");

        try (BufferedWriter xw = new BufferedWriter(new FileWriter(xrefFile))) {
            xw.write("target_va\tfrom_va\tref_type\tsource\tcontaining_function\n");
            for (int i = 2; i < args.length; i++) {
                monitor.checkCancelled();
                Address target = toAddr(Long.decode(args[i]));
                ReferenceIterator refs = currentProgram.getReferenceManager().getReferencesTo(target);
                while (refs.hasNext()) {
                    Reference ref = refs.next();
                    Address from = ref.getFromAddress();
                    Function f = currentProgram.getFunctionManager().getFunctionContaining(from);
                    String fn = f == null ? "" : f.getEntryPoint().toString();
                    xw.write(target + "\t" + from + "\t" + ref.getReferenceType() + "\t" + ref.getSource() + "\t" + fn + "\n");
                    if (f != null) functionSeeds.add(f.getEntryPoint());
                    println("XREF " + target + " <- " + from + " " + ref.getReferenceType() + " fn=" + fn);
                }
            }
        }

        try (BufferedWriter dw = new BufferedWriter(new FileWriter(decompFile))) {
            dw.write("PROGRAM=" + currentProgram.getName() + "\n");
            dw.write("XREF_CONTAINING_FUNCTIONS=" + functionSeeds.size() + "\n");
            for (Address entry : functionSeeds) {
                monitor.checkCancelled();
                Function f = currentProgram.getFunctionManager().getFunctionAt(entry);
                if (f == null) continue;
                dw.write("\n// ===== XREF_FUNCTION=" + entry + " =====\n");
                dw.write("NAME=" + f.getName() + "\nBODY_BYTES=" + f.getBody().getNumAddresses() + "\n");
                DecompileResults result = decompiler.decompileFunction(f, 120, monitor);
                if (result == null || !result.decompileCompleted() || result.getDecompiledFunction() == null) {
                    dw.write("DECOMPILE_FAILED=" + (result == null ? "null result" : result.getErrorMessage()) + "\n");
                    continue;
                }
                dw.write(result.getDecompiledFunction().getC() + "\n");
                dw.flush();
                println("DECOMPILED_XREF_FUNCTION " + entry + " " + f.getName());
            }
        } finally {
            decompiler.dispose();
        }
    }
}
