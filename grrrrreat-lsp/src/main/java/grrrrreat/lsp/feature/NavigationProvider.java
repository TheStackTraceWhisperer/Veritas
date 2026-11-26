package grrrrreat.lsp.feature;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.symbol.SymbolDeclaration;
import grrrrreat.lsp.protocol.LspConversions;
import grrrrreat.model.validation.SourceSpan;
import org.eclipse.lsp4j.DocumentSymbol;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.Location;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.MarkupContent;
import org.eclipse.lsp4j.MarkupKind;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.SymbolInformation;
import org.eclipse.lsp4j.SymbolKind;
import org.eclipse.lsp4j.jsonrpc.messages.Either;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Provides LSP hover, go-to-definition, and document symbol outline from {@link DocumentAnalysis}.
 */
public final class NavigationProvider {

    private NavigationProvider() {
    }

    public static Hover hover(DocumentAnalysis analysis, String uri, Position position) {
        if (analysis == null) {
            return null;
        }
        Optional<SymbolDeclaration> resolved =
                analysis.symbols().resolveAt(uri, position.getLine() + 1, position.getCharacter() + 1);
        if (resolved.isEmpty()) {
            return null;
        }
        SymbolDeclaration declaration = resolved.get();
        String markdown = "**" + declaration.kind() + "** `" + declaration.name() + "`\n\n" + declaration.detail();
        return new Hover(new MarkupContent(MarkupKind.MARKDOWN, markdown));
    }

    public static Either<List<? extends Location>, List<? extends LocationLink>> definition(
            DocumentAnalysis analysis,
            String uri,
            Position position
    ) {
        if (analysis == null) {
            return Either.forLeft(List.of());
        }
        Optional<SymbolDeclaration> resolved =
                analysis.symbols().resolveAt(uri, position.getLine() + 1, position.getCharacter() + 1);
        if (resolved.isEmpty()) {
            return Either.forLeft(List.of());
        }
        SourceSpan span = resolved.get().span();
        Location location = new Location(span.sourceName(), LspConversions.toRange(span));
        return Either.forLeft(List.of(location));
    }

    public static List<Either<SymbolInformation, DocumentSymbol>> documentSymbols(
            DocumentAnalysis analysis,
            String uri
    ) {
        if (analysis == null) {
            return List.of();
        }
        List<Either<SymbolInformation, DocumentSymbol>> symbols = new ArrayList<>();
        for (SymbolDeclaration declaration : analysis.symbols().allDeclarations()) {
            if (!uri.equals(declaration.span().sourceName())) {
                continue;
            }
            Range range = LspConversions.toRange(declaration.span());
            SymbolKind symbolKind = toLspSymbolKind(declaration.kind());
            symbols.add(Either.forRight(
                    new DocumentSymbol(declaration.name(), symbolKind, range, range, declaration.detail())));
        }
        return symbols;
    }

    private static SymbolKind toLspSymbolKind(grrrrreat.antlr.symbol.SymbolKind kind) {
        return switch (kind) {
            case ELEMENT_KIND -> SymbolKind.Struct;
            case RELATION_KIND -> SymbolKind.Interface;
            case ELEMENT -> SymbolKind.Object;
            case VIEW -> SymbolKind.Function;
            case THEME -> SymbolKind.Namespace;
        };
    }
}
