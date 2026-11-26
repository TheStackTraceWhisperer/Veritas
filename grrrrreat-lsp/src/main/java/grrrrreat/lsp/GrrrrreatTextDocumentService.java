package grrrrreat.lsp;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.lsp.feature.CodeActionProvider;
import grrrrreat.lsp.feature.CompletionProvider;
import grrrrreat.lsp.feature.NavigationProvider;
import grrrrreat.lsp.feature.SemanticTokensProvider;
import grrrrreat.lsp.protocol.LspConversions;
import grrrrreat.lsp.workspace.DocumentStore;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.CodeActionParams;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionList;
import org.eclipse.lsp4j.CompletionParams;
import org.eclipse.lsp4j.DefinitionParams;
import org.eclipse.lsp4j.Diagnostic;
import org.eclipse.lsp4j.DidChangeTextDocumentParams;
import org.eclipse.lsp4j.DidCloseTextDocumentParams;
import org.eclipse.lsp4j.DidOpenTextDocumentParams;
import org.eclipse.lsp4j.DidSaveTextDocumentParams;
import org.eclipse.lsp4j.DocumentSymbol;
import org.eclipse.lsp4j.DocumentSymbolParams;
import org.eclipse.lsp4j.Hover;
import org.eclipse.lsp4j.HoverParams;
import org.eclipse.lsp4j.Location;
import org.eclipse.lsp4j.LocationLink;
import org.eclipse.lsp4j.PublishDiagnosticsParams;
import org.eclipse.lsp4j.SemanticTokens;
import org.eclipse.lsp4j.SemanticTokensParams;
import org.eclipse.lsp4j.SymbolInformation;
import org.eclipse.lsp4j.jsonrpc.messages.Either;
import org.eclipse.lsp4j.services.LanguageClient;
import org.eclipse.lsp4j.services.TextDocumentService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * LSP {@link TextDocumentService} facade coordinating {@link DocumentStore} and focused feature providers.
 */
public final class GrrrrreatTextDocumentService implements TextDocumentService {

    private final DocumentStore store = new DocumentStore();
    private volatile LanguageClient client;

    public void setClient(LanguageClient client) {
        this.client = client;
    }

    @Override
    public void didOpen(DidOpenTextDocumentParams parameters) {
        store.putDocument(parameters.getTextDocument().getUri(), parameters.getTextDocument().getText());
        reanalyzeAndPublish();
    }

    @Override
    public void didChange(DidChangeTextDocumentParams parameters) {
        if (!parameters.getContentChanges().isEmpty()) {
            store.putDocument(
                    parameters.getTextDocument().getUri(),
                    parameters.getContentChanges().getLast().getText()
            );
            reanalyzeAndPublish();
        }
    }

    @Override
    public void didClose(DidCloseTextDocumentParams parameters) {
        String uri = parameters.getTextDocument().getUri();
        store.removeDocument(uri);
        if (client != null) {
            client.publishDiagnostics(new PublishDiagnosticsParams(uri, List.of()));
        }
    }

    @Override
    public void didSave(DidSaveTextDocumentParams parameters) {
        if (parameters.getText() != null) {
            store.putDocument(parameters.getTextDocument().getUri(), parameters.getText());
        }
        reanalyzeAndPublish();
    }

    private void reanalyzeAndPublish() {
        Map<String, DocumentAnalysis> analyses = store.reanalyzeAllOpen();
        if (client == null) {
            return;
        }
        for (Map.Entry<String, DocumentAnalysis> entry : analyses.entrySet()) {
            String uri = entry.getKey();
            List<Diagnostic> diagnostics = entry.getValue().diagnosticsForSource(uri).stream()
                    .map(LspConversions::toDiagnostic)
                    .toList();
            client.publishDiagnostics(new PublishDiagnosticsParams(uri, diagnostics));
        }
    }

    @Override
    public CompletableFuture<Either<List<CompletionItem>, CompletionList>> completion(CompletionParams parameters) {
        String uri = parameters.getTextDocument().getUri();
        List<CompletionItem> items = CompletionProvider.complete(
                store.textOf(uri), store.analysisOf(uri).orElse(null), parameters.getPosition());
        return CompletableFuture.completedFuture(Either.forLeft(items));
    }

    @Override
    public CompletableFuture<Hover> hover(HoverParams parameters) {
        String uri = parameters.getTextDocument().getUri();
        return CompletableFuture.completedFuture(
                NavigationProvider.hover(store.analysisOf(uri).orElse(null), uri, parameters.getPosition()));
    }

    @Override
    public CompletableFuture<Either<List<? extends Location>, List<? extends LocationLink>>> definition(
            DefinitionParams parameters
    ) {
        String uri = parameters.getTextDocument().getUri();
        return CompletableFuture.completedFuture(
                NavigationProvider.definition(store.analysisOf(uri).orElse(null), uri, parameters.getPosition()));
    }

    @Override
    public CompletableFuture<List<Either<Command, CodeAction>>> codeAction(CodeActionParams parameters) {
        String uri = parameters.getTextDocument().getUri();
        return CompletableFuture.completedFuture(
                CodeActionProvider.quickFixesForRange(store.analysisOf(uri).orElse(null), uri, parameters.getRange()));
    }

    @Override
    public CompletableFuture<List<Either<SymbolInformation, DocumentSymbol>>> documentSymbol(
            DocumentSymbolParams parameters
    ) {
        String uri = parameters.getTextDocument().getUri();
        return CompletableFuture.completedFuture(
                NavigationProvider.documentSymbols(store.analysisOf(uri).orElse(null), uri));
    }

    @Override
    public CompletableFuture<SemanticTokens> semanticTokensFull(SemanticTokensParams parameters) {
        String uri = parameters.getTextDocument().getUri();
        return CompletableFuture.completedFuture(SemanticTokensProvider.provide(
                store.textOf(uri), store.analysisOf(uri).orElse(null), uri));
    }

    public Optional<DocumentAnalysis> latestAnalysis(String uri) {
        return store.analysisOf(uri);
    }
}
