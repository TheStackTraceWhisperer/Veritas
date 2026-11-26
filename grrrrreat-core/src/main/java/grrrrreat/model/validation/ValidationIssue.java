package grrrrreat.model.validation;

import java.util.Objects;

/**
 * Represents a validation finding produced while checking a {@link grrrrreat.model.Model} or its elements.
 * May optionally carry a {@link SourceSpan} for editor/LSP diagnostics.
 */
public record ValidationIssue(
        Severity severity,
        String code,
        String message,
        String targetId,
        SourceSpan span
) {
    public ValidationIssue(Severity severity, String code, String message, String targetId) {
        this(severity, code, message, targetId, null);
    }

    public ValidationIssue {
        Objects.requireNonNull(severity, "severity must not be null");
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    public enum Severity {
        ERROR,
        WARNING
    }

    public static ValidationIssue error(String code, String message, String targetId) {
        return new ValidationIssue(Severity.ERROR, code, message, targetId, null);
    }

    public static ValidationIssue error(String code, String message, String targetId, SourceSpan span) {
        return new ValidationIssue(Severity.ERROR, code, message, targetId, span);
    }

    public static ValidationIssue warning(String code, String message, String targetId) {
        return new ValidationIssue(Severity.WARNING, code, message, targetId, null);
    }

    public static ValidationIssue warning(String code, String message, String targetId, SourceSpan span) {
        return new ValidationIssue(Severity.WARNING, code, message, targetId, span);
    }
}
