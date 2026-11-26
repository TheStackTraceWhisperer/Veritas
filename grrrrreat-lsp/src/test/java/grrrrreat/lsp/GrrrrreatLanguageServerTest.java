package grrrrreat.lsp;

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
import org.eclipse.lsp4j.ShowMessageRequestParams;
import org.eclipse.lsp4j.SymbolInformation;
import org.eclipse.lsp4j.TextDocumentContentChangeEvent;
import org.eclipse.lsp4j.TextDocumentIdentifier;
import org.eclipse.lsp4j.TextDocumentItem;
import org.eclipse.lsp4j.VersionedTextDocumentIdentifier;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.eclipse.lsp4j.services.LanguageClient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class GrrrrreatLanguageServerTest {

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
        GrrrrreatLanguageServer server = new GrrrrreatLanguageServer();
        server.connect(client);
        server.initialize(new InitializeParams()).get();

        String modelUri = "inmemory:///project/model.grr";
        String viewsUri = "inmemory:///project/views.grr";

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
                new TextDocumentItem(modelUri, "grrrrreat", 1, brokenModel)));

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

        // 4. Open views.grr importing model.grr (from unsaved LSP buffer!)
        String viewsText = """
                import "model.grr"
                views {
                    view main "Main" {
                        scope ctrl depth=1
                    }
                }
                """;
        server.getTextDocumentService().didOpen(new DidOpenTextDocumentParams(
                new TextDocumentItem(viewsUri, "grrrrreat", 1, viewsText)));
        assertTrue(client.diagnosticsByUri.get(viewsUri).isEmpty());

        // 5. Cross-file Go-to-Definition from 'ctrl' on line 3 in views.grr -> model.grr line 5
        Either<List<? extends Location>, List<? extends LocationLink>> definitionResult =
                server.getTextDocumentService().definition(new DefinitionParams(
                        new TextDocumentIdentifier(viewsUri), new Position(3, 15))).get();
        assertFalse(definitionResult.getLeft().isEmpty());
        Location location = definitionResult.getLeft().getFirst();
        assertEquals(modelUri, location.getUri());
        assertEquals(5, location.getRange().getStart().getLine());

        // 6. Hover on 'ctrl' in views.grr returns element details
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

        // 8. DocumentSymbol lists elements & kinds in model.grr
        List<Either<SymbolInformation, DocumentSymbol>> documentSymbols =
                server.getTextDocumentService().documentSymbol(
                        new DocumentSymbolParams(new TextDocumentIdentifier(modelUri))).get();
        assertTrue(documentSymbols.stream().anyMatch(symbol -> symbol.getRight().getName().equals("ctrl")));
    }
}
