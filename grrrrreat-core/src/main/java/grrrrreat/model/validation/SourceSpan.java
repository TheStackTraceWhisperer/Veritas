package grrrrreat.model.validation;

/**
 * 1-based source code location span for diagnostics, LSP squiggles, and go-to-definition.
 */
public record SourceSpan(
        String sourceName,
        int startLine,
        int startColumn,
        int endLine,
        int endColumn
) {
    public SourceSpan {
        if (startLine < 1 || startColumn < 1 || endLine < 1 || endColumn < 1) {
            throw new IllegalArgumentException("SourceSpan line and column numbers must be >= 1");
        }
        if (endLine < startLine || (endLine == startLine && endColumn < startColumn)) {
            throw new IllegalArgumentException("SourceSpan end must not precede start");
        }
    }

    public static SourceSpan point(String sourceName, int line, int column) {
        return new SourceSpan(sourceName, line, column, line, column);
    }
}
