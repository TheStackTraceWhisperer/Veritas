package veritas.cli.command;

import veritas.antlr.VeritasEngine;
import veritas.cli.CliArguments;

import java.io.PrintStream;
import java.util.Objects;

/**
 * Parses CLI flags and dispatches {@code validate}, {@code render}, and {@code help} commands.
 */
public final class CommandRunner {

    private final PrintStream outputStream;
    private final PrintStream errorStream;
    private final VeritasEngine engine;

    public CommandRunner(PrintStream outputStream, PrintStream errorStream) {
        this.outputStream = Objects.requireNonNull(outputStream, "outputStream must not be null");
        this.errorStream = Objects.requireNonNull(errorStream, "errorStream must not be null");
        this.engine = VeritasEngine.createDefault();
    }

    public int run(String[] rawArguments) {
        CliArguments arguments = CliArguments.parse(rawArguments);
        if (arguments.parseError() != null) {
            errorStream.println("ERROR: " + arguments.parseError());
            printUsage(errorStream);
            return 1;
        }
        if (arguments.helpRequested() || "help".equals(arguments.command())) {
            printUsage(outputStream);
            return 0;
        }
        DiagnosticPrinter diagnosticPrinter = new DiagnosticPrinter(errorStream);
        return switch (arguments.command()) {
            case "validate" -> new ValidateCommand(engine, diagnosticPrinter, outputStream, errorStream)
                    .execute(arguments);
            case "render" -> new RenderCommand(engine, diagnosticPrinter, outputStream, errorStream)
                    .execute(arguments);
            default -> {
                errorStream.println("ERROR: Unknown command '" + arguments.command() + "'");
                printUsage(errorStream);
                yield 1;
            }
        };
    }

    private static void printUsage(PrintStream stream) {
        stream.println("""
                Usage:
                  veritas validate <file.vrt> [<more.vrt>...]
                  veritas render <file.vrt> [--views <views.vrt>] [--view <key>] [--out <file.html>]
                  veritas help
                """);
    }
}
