package grrrrreat.antlr.symbol;

import grrrrreat.model.validation.SourceSpan;

import java.util.Objects;

/**
 * Recorded declaration of a kind, relation, element, view, or theme with its {@link SourceSpan}.
 */
public record SymbolDeclaration(SymbolKind kind, String name, String detail, SourceSpan span) {
    public SymbolDeclaration {
        Objects.requireNonNull(kind);
        Objects.requireNonNull(name);
        Objects.requireNonNull(span);
    }
}
