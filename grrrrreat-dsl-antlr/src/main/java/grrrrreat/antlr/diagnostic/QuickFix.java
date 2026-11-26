package grrrrreat.antlr.diagnostic;

import grrrrreat.model.validation.SourceSpan;

import java.util.Objects;

/**
 * A suggested source replacement for fixing a semantic diagnostic (used by LSP code actions).
 */
public record QuickFix(
        String title,
        SourceSpan span,
        String replacement,
        String diagnosticCode
) {
    public QuickFix {
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(span, "span must not be null");
        Objects.requireNonNull(replacement, "replacement must not be null");
    }
}
