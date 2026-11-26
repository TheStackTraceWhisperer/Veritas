package grrrrreat.antlr.symbol;

import grrrrreat.model.validation.SourceSpan;

import java.util.Objects;

/**
 * Recorded reference site pointing to a {@link SymbolDeclaration} by {@link SymbolKind} and name.
 */
public record SymbolReference(SymbolKind kind, String name, SourceSpan span) {
    public SymbolReference {
        Objects.requireNonNull(kind);
        Objects.requireNonNull(name);
        Objects.requireNonNull(span);
    }
}
