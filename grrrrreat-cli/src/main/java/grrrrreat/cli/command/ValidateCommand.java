package grrrrreat.cli.command;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.GrrrrreatEngine;
import grrrrreat.cli.CliArguments;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;

/**
 * Executes the {@code validate} CLI subcommand on one or more {@code .grr} files.
 */
final class ValidateCommand {

    private final GrrrrreatEngine engine;
    private final DiagnosticPrinter diagnosticPrinter;
    private final PrintStream outputStream;
    private final PrintStream errorStream;

    ValidateCommand(
            GrrrrreatEngine engine,
            DiagnosticPrinter diagnosticPrinter,
            PrintStream outputStream,
            PrintStream errorStream
    ) {
        this.engine = engine;
        this.diagnosticPrinter = diagnosticPrinter;
        this.outputStream = outputStream;
        this.errorStream = errorStream;
    }

    int execute(CliArguments arguments) {
        if (arguments.inputFiles().isEmpty()) {
            errorStream.println("Usage: grrrrreat validate <file.grr> [<more.grr>...]");
            return 1;
        }
        boolean anyErrors = false;
        for (Path inputFile : arguments.inputFiles()) {
            if (!validateSingleFile(inputFile)) {
                anyErrors = true;
            }
        }
        return anyErrors ? 1 : 0;
    }

    private boolean validateSingleFile(Path inputFile) {
        try {
            DocumentAnalysis analysis = engine.analyze(inputFile);
            if (!analysis.diagnostics().isEmpty()) {
                diagnosticPrinter.printDiagnostics(analysis);
            }
            if (analysis.hasErrors()) {
                return false;
            }
            outputStream.println("OK " + inputFile + summarize(analysis));
            return true;
        } catch (IOException exception) {
            errorStream.println("ERROR reading '" + inputFile + "': " + exception.getMessage());
            return false;
        }
    }

    private static String summarize(DocumentAnalysis analysis) {
        int elementCount = analysis.model() != null ? analysis.model().elements().size() : 0;
        int viewCount = analysis.viewSet() != null ? analysis.viewSet().all().size() : 0;
        return " (" + elementCount + " elements, " + viewCount + " views)";
    }
}
