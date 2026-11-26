package grrrrreat.lsp.protocol;

import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DiagnosticSeverity;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;

/**
 * Converts {@code grrrrreat-core} 1-based inclusive {@link SourceSpan}s and {@link ValidationIssue}s
 * into 0-based LSP {@link Range}s and {@link Diagnostic}s.
 */
public final class LspConversions {

    private LspConversions() {
    }

    public static Range toRange(SourceSpan span) {
        if (span == null) {
            return new Range(new Position(0, 0), new Position(0, 1));
        }
        int startLine = Math.max(0, span.startLine() - 1);
        int startCharacter = Math.max(0, span.startColumn() - 1);
        int endLine = Math.max(startLine, span.endLine() - 1);
        // SourceSpan endColumn is 1-based inclusive; LSP end character is 0-based exclusive
        int endCharacter = Math.max(0, span.endColumn());
        return new Range(new Position(startLine, startCharacter), new Position(endLine, endCharacter));
    }

    public static Diagnostic toDiagnostic(ValidationIssue issue) {
        Diagnostic diagnostic = new Diagnostic();
        diagnostic.setRange(toRange(issue.span()));
        diagnostic.setSeverity(issue.severity() == ValidationIssue.Severity.WARNING
                ? DiagnosticSeverity.Warning
                : DiagnosticSeverity.Error);
        diagnostic.setCode(issue.code());
        diagnostic.setSource("grrrrreat");
        diagnostic.setMessage(issue.message());
        return diagnostic;
    }

    public static boolean rangesOverlap(Range first, Range second) {
        if (first == null || second == null) {
            return true;
        }
        if (compare(first.getEnd(), second.getStart()) < 0) {
            return false;
        }
        if (compare(second.getEnd(), first.getStart()) < 0) {
            return false;
        }
        return true;
    }

    private static int compare(Position first, Position second) {
        int lineComparison = Integer.compare(first.getLine(), second.getLine());
        return lineComparison != 0
                ? lineComparison
                : Integer.compare(first.getCharacter(), second.getCharacter());
    }
}
