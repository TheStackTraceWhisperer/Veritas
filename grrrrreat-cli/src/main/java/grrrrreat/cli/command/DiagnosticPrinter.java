package grrrrreat.cli.command;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.diagnostic.QuickFix;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;

import java.io.PrintStream;
import java.util.Objects;

/**
 * Formats compiler diagnostics and quick-fix hints to an error stream.
 */
public final class DiagnosticPrinter {

    private final PrintStream errorStream;

    public DiagnosticPrinter(PrintStream errorStream) {
        this.errorStream = Objects.requireNonNull(errorStream, "errorStream must not be null");
    }

    public void printDiagnostics(DocumentAnalysis analysis) {
        for (ValidationIssue issue : analysis.diagnostics()) {
            errorStream.println(formatIssue(issue));
            printQuickFixHint(analysis, issue);
        }
    }

    private static String formatIssue(ValidationIssue issue) {
        String location = formatLocation(issue.span());
        return issue.severity() + " " + location + "[" + issue.code() + "] " + issue.message();
    }

    private static String formatLocation(SourceSpan span) {
        if (span == null) {
            return "";
        }
        return span.sourceName() + ":" + span.startLine() + ":" + span.startColumn() + " ";
    }

    private void printQuickFixHint(DocumentAnalysis analysis, ValidationIssue issue) {
        for (QuickFix quickFix : analysis.quickFixes()) {
            if (Objects.equals(quickFix.diagnosticCode(), issue.code())
                    && Objects.equals(quickFix.span(), issue.span())) {
                errorStream.println("  hint: " + quickFix.title());
            }
        }
    }
}
