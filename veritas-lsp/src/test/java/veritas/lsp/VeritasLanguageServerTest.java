package veritas.lsp;

import veritas.lsp.feature.SemanticTokensProvider;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.CodeActionContext;
import org.eclipse.lsp4j.CodeActionParams;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.CompletionContext;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionParams;
import org.eclipse.lsp4j.DefinitionParams;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DidChangeTextDocumentParams;
import org.eclipse.lsp4j.DidOpenTextDocumentParams;
import org.eclipse.lsp4j.DocumentSymbol;
import org.eclipse.lsp4j.DocumentSymbolParams;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.HoverParams;
import org.eclipse.lsp4j.InitializeParams;
import org.eclipse.lsp4j.Location;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.MessageActionItem;
import org.eclipse.lsp4j.MessageParams;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.PublishDiagnosticsParams;
import org.eclipse.lsp4j.SemanticTokens;
import org.eclipse.lsp4j.SemanticTokensParams;
import org.eclipse.lsp4j.ShowMessageRequestParams;
import org.eclipse.lsp4j.SymbolInformation;
import org.eclipse.lsp4j.TextDocumentContentChangeEvent;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.eclipse.lsp4j.TextDocumentItem;
import org.eclipse.lsp4j.VersionedTextDocumentIdentifier;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.eclipse.lsp4j.services.LanguageClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class VeritasLanguageServerTest {

    private static final class RecordingClient implements LanguageClient {
        final Map<String, List<Diagnostic>> diagnosticsByUri = new ConcurrentHashMap<>();

        @Override public void telemetryEvent(Object object) {}
        @Override public void publishDiagnostics(PublishDiagnosticsParams diagnostics) {
            diagnosticsByUri.put(diagnostics.getUri(), diagnostics.getDiagnostics());
        }
        @Override public void showMessage(MessageParams messageParams) {}
        @Override public CompletableFuture<MessageActionItem> showMessageRequest(ShowMessageRequestParams requestParams) {
            return CompletableFuture.completedFuture(null);
        }
        @Override public void logMessage(MessageParams message) {}
    }

    @Test
    void publishesLiveDiagnosticsQuickFixesCompletionsHoverAndCrossFileGoToDefinition() throws Exception {
        RecordingClient client = new RecordingClient();
        VeritasLanguageServer server = new VeritasLanguageServer();
        server.connect(client);
        server.initialize(new InitializeParams()).get();

        String modelUri = "inmemory:///project/model.vrt";
        String viewsUri = "inmemory:///project/views.vrt";

        String brokenModel = """
                model "LSP Demo" {
                    vocabulary v {
                        kind class
                        relation calls
                    }
                    calss ctrl "Controller"
                    class svc "Service"
                    ctrl -> svc : calls "ok"
                }
                """;

        server.getTextDocumentService().didOpen(new DidOpenTextDocumentParams(
                new TextDocumentItem(modelUri, "veritas", 1, brokenModel)));

        // 1. Live diagnostic published on line 5 (0-based) for 'calss'
        List<Diagnostic> diagnostics = client.diagnosticsByUri.get(modelUri);
        assertNotNull(diagnostics);
        assertEquals(1, diagnostics.size());
        Diagnostic kindDiagnostic = diagnostics.getFirst();
        assertEquals("UNKNOWN_ELEMENT_KIND", kindDiagnostic.getCode().getLeft());
        assertEquals(5, kindDiagnostic.getRange().getStart().getLine());
        assertTrue(kindDiagnostic.getMessage().contains("Did you mean 'class'?"));

        // 2. QuickFix CodeAction proposes replacing 'calss' -> 'class'
        List<Either<Command, CodeAction>> actions = server.getTextDocumentService().codeAction(
                new CodeActionParams(
                        new TextDocumentIdentifier(modelUri),
                        kindDiagnostic.getRange(),
                        new CodeActionContext(diagnostics)
                )
        ).get();
        assertFalse(actions.isEmpty());
        CodeAction fix = actions.getFirst().getRight();
        assertEquals("class", fix.getEdit().getChanges().get(modelUri).getFirst().getNewText());

        // 3. Apply fix via didChange -> diagnostics clear
        String fixedModel = brokenModel.replace("calss ctrl", "class ctrl");
        server.getTextDocumentService().didChange(new DidChangeTextDocumentParams(
                new VersionedTextDocumentIdentifier(modelUri, 2),
                List.of(new TextDocumentContentChangeEvent(fixedModel))
        ));
        assertTrue(client.diagnosticsByUri.get(modelUri).isEmpty(), "Diagnostics should clear after fix");

        // 4. Open views.vrt importing model.vrt (from unsaved LSP buffer!)
        String viewsText = """
                import "model.vrt"
                views {
                    view main "Main" {
                        scope ctrl depth=1
                    }
                }
                """;
        server.getTextDocumentService().didOpen(new DidOpenTextDocumentParams(
                new TextDocumentItem(viewsUri, "veritas", 1, viewsText)));
        assertTrue(client.diagnosticsByUri.get(viewsUri).isEmpty());

        // 5. Cross-file Go-to-Definition from 'ctrl' on line 3 in views.vrt -> model.vrt line 5
        Either<List<? extends Location>, List<? extends LocationLink>> definitionResult =
                server.getTextDocumentService().definition(new DefinitionParams(
                        new TextDocumentIdentifier(viewsUri), new Position(3, 15))).get();
        assertFalse(definitionResult.getLeft().isEmpty());
        Location location = definitionResult.getLeft().getFirst();
        assertEquals(modelUri, location.getUri());
        assertEquals(5, location.getRange().getStart().getLine());

        // 6. Hover on 'ctrl' in views.vrt returns element details
        Hover hover = server.getTextDocumentService().hover(new HoverParams(
                new TextDocumentIdentifier(viewsUri), new Position(3, 15))).get();
        assertNotNull(hover);
        assertTrue(hover.getContents().getRight().getValue().contains("Controller"));

        // 7. Completion after ':' offers 'calls'; after '-> ' offers element IDs
        String editingModel = """
                model "LSP Demo" {
                    vocabulary v {
                        kind class
                        relation calls
                    }
                    class ctrl "Controller"
                    class svc "Service"
                    ctrl -> svc : calls "ok"
                    ctrl -> svc : 
                    ctrl -> 
                }
                """;
        server.getTextDocumentService().didChange(new DidChangeTextDocumentParams(
                new VersionedTextDocumentIdentifier(modelUri, 3),
                List.of(new TextDocumentContentChangeEvent(editingModel))
        ));
        List<CompletionItem> relationItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(modelUri), new Position(8, 18), new CompletionContext())).get().getLeft();
        assertTrue(relationItems.stream().anyMatch(item -> item.getLabel().equals("calls")));

        List<CompletionItem> identifierItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(modelUri), new Position(9, 12), new CompletionContext())).get().getLeft();
        assertTrue(identifierItems.stream().anyMatch(item -> item.getLabel().equals("svc")));

        // 7b. Completion after 'icon = ', 'layout = ', 'arrowHead = ', 'viewer = ', 'algorithm = ', 'edgeRouting = '
        String stylingViews = """
                import "model.vrt"
                views {
                    styles {
                        node kind=class {
                            icon = 
                        }
                        edge tag=back-flow {
                            layout = 
                            arrowHead = 
                        }
                    }
                    view main {
                        viewer = 
                        algorithm = 
                        edgeRouting = 
                    }
                }
                """;
        server.getTextDocumentService().didChange(new DidChangeTextDocumentParams(
                new VersionedTextDocumentIdentifier(viewsUri, 2),
                List.of(new TextDocumentContentChangeEvent(stylingViews))));
        List<CompletionItem> iconItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(4, 20), new CompletionContext())).get().getLeft();
        assertTrue(iconItems.stream().anyMatch(item -> item.getLabel().equals("\"fa-solid fa-database\"")));

        List<CompletionItem> layoutItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(7, 21), new CompletionContext())).get().getLeft();
        assertTrue(layoutItems.stream().anyMatch(item -> item.getLabel().equals("\"reverse\"")));

        List<CompletionItem> arrowHeadItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(8, 24), new CompletionContext())).get().getLeft();
        assertTrue(arrowHeadItems.stream().anyMatch(item -> item.getLabel().equals("\"hollow\"")));

        List<CompletionItem> viewerItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(12, 20), new CompletionContext())).get().getLeft();
        assertTrue(viewerItems.stream().anyMatch(item -> item.getLabel().equals("force3d")));
        assertTrue(viewerItems.stream().anyMatch(item -> item.getLabel().equals("cytoscape")));

        List<CompletionItem> algorithmItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(13, 25), new CompletionContext())).get().getLeft();
        assertTrue(algorithmItems.stream().anyMatch(item -> item.getLabel().equals("\"radial\"")));

        List<CompletionItem> routingItems = server.getTextDocumentService().completion(new CompletionParams(
                new TextDocumentIdentifier(viewsUri), new Position(14, 25), new CompletionContext())).get().getLeft();
        assertTrue(routingItems.stream().anyMatch(item -> item.getLabel().equals("\"splines\"")));

        // 8. DocumentSymbol lists elements & kinds in model.vrt
        List<Either<SymbolInformation, DocumentSymbol>> documentSymbols =
                server.getTextDocumentService().documentSymbol(
                        new DocumentSymbolParams(new TextDocumentIdentifier(modelUri))).get();
        assertTrue(documentSymbols.stream().anyMatch(symbol -> symbol.getRight().getName().equals("ctrl")));
    }

    @Test
    void publishesSemanticTokensForKindsRelationsElementsPropertiesStringsOperatorsAndComments() throws Exception {
        VeritasLanguageServer server = new VeritasLanguageServer();
        server.initialize(new InitializeParams()).get();

        String uri = "inmemory:///project/semantic.vrt";
        String source = """
                // header comment
                model "Semantic Demo" {
                    vocabulary v {
                        kind class
                        relation calls
                    }
                    class ctrl "Controller" {
                        owner = "orders-team"
                    }
                    class svc "Service"
                    ctrl -> svc : calls "submit()"
                }
                """;
        server.getTextDocumentService().didOpen(new DidOpenTextDocumentParams(
                new TextDocumentItem(uri, "veritas", 1, source)));

        SemanticTokens semanticTokens = server.getTextDocumentService()
                .semanticTokensFull(new SemanticTokensParams(new TextDocumentIdentifier(uri)))
                .get();
        List<DecodedToken> decoded = decode(semanticTokens.getData());

        // Line 0: // header comment -> comment
        assertToken(decoded, 0, 0, SemanticTokensProvider.TOKEN_COMMENT, 0);
        // Line 1: model -> keyword, "Semantic Demo" -> string
        assertToken(decoded, 1, 0, SemanticTokensProvider.TOKEN_KEYWORD, 0);
        assertToken(decoded, 1, 6, SemanticTokensProvider.TOKEN_STRING, 0);
        // Line 3: kind -> keyword, class -> type + declaration
        assertToken(decoded, 3, 8, SemanticTokensProvider.TOKEN_KEYWORD, 0);
        assertToken(decoded, 3, 13, SemanticTokensProvider.TOKEN_TYPE, SemanticTokensProvider.MODIFIER_DECLARATION);
        // Line 4: relation -> keyword, calls -> function + declaration
        assertToken(decoded, 4, 8, SemanticTokensProvider.TOKEN_KEYWORD, 0);
        assertToken(decoded, 4, 17, SemanticTokensProvider.TOKEN_FUNCTION, SemanticTokensProvider.MODIFIER_DECLARATION);
        // Line 6: class -> type (ref), ctrl -> variable + declaration, "Controller" -> string
        assertToken(decoded, 6, 4, SemanticTokensProvider.TOKEN_TYPE, 0);
        assertToken(decoded, 6, 10, SemanticTokensProvider.TOKEN_VARIABLE, SemanticTokensProvider.MODIFIER_DECLARATION);
        assertToken(decoded, 6, 15, SemanticTokensProvider.TOKEN_STRING, 0);
        // Line 7: owner -> property, = -> operator, "orders-team" -> string
        assertToken(decoded, 7, 8, SemanticTokensProvider.TOKEN_PROPERTY, 0);
        assertToken(decoded, 7, 14, SemanticTokensProvider.TOKEN_OPERATOR, 0);
        assertToken(decoded, 7, 16, SemanticTokensProvider.TOKEN_STRING, 0);
        // Line 10: ctrl -> variable, -> -> operator, svc -> variable, : -> operator, calls -> function
        assertToken(decoded, 10, 4, SemanticTokensProvider.TOKEN_VARIABLE, 0);
        assertToken(decoded, 10, 9, SemanticTokensProvider.TOKEN_OPERATOR, 0);
        assertToken(decoded, 10, 12, SemanticTokensProvider.TOKEN_VARIABLE, 0);
        assertToken(decoded, 10, 16, SemanticTokensProvider.TOKEN_OPERATOR, 0);
        assertToken(decoded, 10, 18, SemanticTokensProvider.TOKEN_FUNCTION, 0);
    }

    private static List<DecodedToken> decode(List<Integer> data) {
        List<DecodedToken> tokens = new ArrayList<>();
        int line = 0;
        int column = 0;
        for (int index = 0; index + 4 < data.size(); index += 5) {
            int deltaLine = data.get(index);
            int deltaColumn = data.get(index + 1);
            line += deltaLine;
            column = deltaLine == 0 ? column + deltaColumn : deltaColumn;
            tokens.add(new DecodedToken(
                    line, column, data.get(index + 2), data.get(index + 3), data.get(index + 4)));
        }
        return tokens;
    }

    private static void assertToken(
            List<DecodedToken> tokens,
            int line,
            int column,
            int expectedType,
            int expectedModifiers
    ) {
        DecodedToken match = tokens.stream()
                .filter(token -> token.line() == line && token.column() == column)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No semantic token at " + line + ":" + column));
        assertEquals(expectedType, match.type(), "Wrong token type at " + line + ":" + column);
        assertEquals(expectedModifiers, match.modifiers(), "Wrong token modifiers at " + line + ":" + column);
    }

    private record DecodedToken(int line, int column, int length, int type, int modifiers) {
    }
}
