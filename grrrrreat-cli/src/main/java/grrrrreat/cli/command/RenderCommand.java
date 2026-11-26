package grrrrreat.cli.command;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.GrrrrreatCompiler;
import grrrrreat.antlr.GrrrrreatEngine;
import grrrrreat.cli.CliArguments;
import grrrrreat.model.Model;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Executes the {@code render} CLI subcommand to compile {@code .grr} models/views and write interactive HTML.
 */
final class RenderCommand {

    private final GrrrrreatEngine engine;
    private final GrrrrreatCompiler compiler;
    private final DiagnosticPrinter diagnosticPrinter;
    private final PrintStream outputStream;
    private final PrintStream errorStream;

    RenderCommand(
            GrrrrreatEngine engine,
            DiagnosticPrinter diagnosticPrinter,
            PrintStream outputStream,
            PrintStream errorStream
    ) {
        this.engine = engine;
        this.compiler = new GrrrrreatCompiler(engine.supportedViewers());
        this.diagnosticPrinter = diagnosticPrinter;
        this.outputStream = outputStream;
        this.errorStream = errorStream;
    }

    int execute(CliArguments arguments) {
        if (arguments.inputFiles().size() != 1) {
            errorStream.println("Usage: grrrrreat render <file.grr> [--views <views.grr>] [--view <key>] [--out <out.html>]");
            return 1;
        }
        Path primaryFile = arguments.inputFiles().getFirst();
        try {
            ViewSet viewSet = compileViewSet(primaryFile, arguments.viewsFile());
            if (viewSet == null) {
                return 1;
            }
            return writeRenderedHtml(viewSet, arguments);
        } catch (Exception exception) {
            errorStream.println("ERROR: " + exception.getMessage());
            return 1;
        }
    }

    private ViewSet compileViewSet(Path primaryFile, Path viewsFile) throws IOException {
        DocumentAnalysis primaryAnalysis = engine.analyze(primaryFile);
        if (!primaryAnalysis.diagnostics().isEmpty()) {
            diagnosticPrinter.printDiagnostics(primaryAnalysis);
        }
        if (primaryAnalysis.hasErrors()) {
            return null;
        }
        if (viewsFile == null) {
            if (primaryAnalysis.viewSet() == null) {
                errorStream.println("ERROR: File '" + primaryFile + "' did not declare any views.");
                return null;
            }
            return primaryAnalysis.viewSet();
        }
        return compileSeparateViewsFile(primaryFile, primaryAnalysis.model(), viewsFile);
    }

    private ViewSet compileSeparateViewsFile(Path modelFile, Model model, Path viewsFile) throws IOException {
        if (model == null) {
            errorStream.println("ERROR: File '" + modelFile + "' did not declare a model.");
            return null;
        }
        DocumentAnalysis viewsAnalysis = compiler.compileViews(viewsFile, model);
        if (!viewsAnalysis.diagnostics().isEmpty()) {
            diagnosticPrinter.printDiagnostics(viewsAnalysis);
        }
        if (viewsAnalysis.hasErrors() || viewsAnalysis.viewSet() == null) {
            return null;
        }
        return viewsAnalysis.viewSet();
    }

    private int writeRenderedHtml(ViewSet viewSet, CliArguments arguments) throws IOException {
        Path outputFile = resolveOutputFile(arguments);
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }
        String html = renderSelectedHtml(viewSet, arguments.viewKey());
        Files.writeString(outputFile, html);
        outputStream.println("Rendered " + outputFile.toAbsolutePath().normalize()
                + " (" + (arguments.viewKey() != null ? "view '" + arguments.viewKey() + "'" : viewSet.all().size() + " views")
                + ")");
        return 0;
    }

    private String renderSelectedHtml(ViewSet viewSet, String viewKey) {
        if (viewKey == null || viewKey.isBlank()) {
            return engine.renderHtml(viewSet);
        }
        ResolvedView view = viewSet.get(viewKey);
        return engine.renderHtml(view);
    }

    private static Path resolveOutputFile(CliArguments arguments) {
        if (arguments.outputFile() != null) {
            return arguments.outputFile();
        }
        if (arguments.viewKey() != null && !arguments.viewKey().isBlank()) {
            return Path.of(arguments.viewKey() + ".html");
        }
        return Path.of("index.html");
    }
}
