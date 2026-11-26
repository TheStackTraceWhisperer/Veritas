package grrrrreat.antlr.symbol;

import grrrrreat.model.validation.SourceSpan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Tracks declarations and references with {@link SourceSpan}s across a compiled document and its imports
 * for LSP hover, go-to-definition, and completions.
 */
public final class SymbolTable {

    private final Map<SymbolKind, Map<String, SymbolDeclaration>> declarations = new LinkedHashMap<>();
    private final List<SymbolReference> references = new ArrayList<>();

    public SymbolTable() {
        for (SymbolKind symbolKind : SymbolKind.values()) {
            declarations.put(symbolKind, new LinkedHashMap<>());
        }
    }

    public void addDeclaration(SymbolKind kind, String name, String detail, SourceSpan span) {
        if (kind == null || name == null || span == null) {
            return;
        }
        declarations.get(kind).putIfAbsent(name, new SymbolDeclaration(kind, name, detail == null ? "" : detail, span));
    }

    public void addReference(SymbolKind kind, String name, SourceSpan span) {
        if (kind == null || name == null || span == null) {
            return;
        }
        references.add(new SymbolReference(kind, name, span));
    }

    public Optional<SymbolDeclaration> findDeclaration(SymbolKind kind, String name) {
        return Optional.ofNullable(declarations.getOrDefault(kind, Map.of()).get(name));
    }

    public Map<String, SymbolDeclaration> declarationsOf(SymbolKind kind) {
        return Collections.unmodifiableMap(declarations.getOrDefault(kind, Map.of()));
    }

    public List<SymbolDeclaration> allDeclarations() {
        List<SymbolDeclaration> all = new ArrayList<>();
        for (Map<String, SymbolDeclaration> map : declarations.values()) {
            all.addAll(map.values());
        }
        return Collections.unmodifiableList(all);
    }

    public List<SymbolReference> referencesTo(SymbolKind kind, String name) {
        return references.stream()
                .filter(reference -> reference.kind() == kind && reference.name().equals(name))
                .toList();
    }

    public List<SymbolReference> allReferences() {
        return Collections.unmodifiableList(references);
    }

    /**
     * Resolves the symbol (reference first, then declaration) at the given 1-based line and column.
     */
    public Optional<SymbolDeclaration> resolveAt(String sourceName, int lineOneBased, int columnOneBased) {
        for (SymbolReference reference : references) {
            if (contains(reference.span(), sourceName, lineOneBased, columnOneBased)) {
                return findDeclaration(reference.kind(), reference.name());
            }
        }
        for (Map<String, SymbolDeclaration> map : declarations.values()) {
            for (SymbolDeclaration declaration : map.values()) {
                if (contains(declaration.span(), sourceName, lineOneBased, columnOneBased)) {
                    return Optional.of(declaration);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean contains(SourceSpan span, String sourceName, int line, int column) {
        if (span == null || !Objects.equals(span.sourceName(), sourceName)) {
            return false;
        }
        if (line < span.startLine() || line > span.endLine()) {
            return false;
        }
        if (line == span.startLine() && column < span.startColumn()) {
            return false;
        }
        if (line == span.endLine() && column > span.endColumn()) {
            return false;
        }
        return true;
    }
}
