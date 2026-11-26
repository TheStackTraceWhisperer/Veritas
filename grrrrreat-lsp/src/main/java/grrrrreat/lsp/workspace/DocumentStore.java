package grrrrreat.lsp.workspace;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.GrrrrreatCompiler;
import grrrrreat.antlr.SourceResolver;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks open LSP document buffers and latest {@link DocumentAnalysis} results, providing
 * an overlay {@link SourceResolver} that prefers unsaved editor buffers over disk files.
 */
public final class DocumentStore {

    private final GrrrrreatCompiler compiler = new GrrrrreatCompiler();
    private final Map<String, String> openDocuments = new ConcurrentHashMap<>();
    private final Map<String, DocumentAnalysis> analyses = new ConcurrentHashMap<>();

    public void putDocument(String uri, String text) {
        openDocuments.put(uri, text);
    }

    public void removeDocument(String uri) {
        openDocuments.remove(uri);
        analyses.remove(uri);
    }

    public String textOf(String uri) {
        return openDocuments.getOrDefault(uri, "");
    }

    public Optional<DocumentAnalysis> analysisOf(String uri) {
        return Optional.ofNullable(analyses.get(uri));
    }

    public Map<String, DocumentAnalysis> reanalyzeAllOpen() {
        SourceResolver resolver = this::resolveImport;
        for (Map.Entry<String, String> entry : openDocuments.entrySet()) {
            String uri = entry.getKey();
            DocumentAnalysis analysis = compiler.analyze(entry.getValue(), uri, resolver);
            analyses.put(uri, analysis);
        }
        return analyses;
    }

    private Optional<SourceResolver.ResolvedSource> resolveImport(String importPath, String fromSourceName) {
        try {
            URI resolved = URI.create(fromSourceName).resolve(importPath).normalize();
            Optional<SourceResolver.ResolvedSource> exactOpen = findOpenDocument(resolved);
            if (exactOpen.isPresent()) {
                return exactOpen;
            }
            Optional<SourceResolver.ResolvedSource> matchedOpen = findOpenDocumentByPath(resolved);
            if (matchedOpen.isPresent()) {
                return matchedOpen;
            }
            return findDiskDocument(resolved);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private Optional<SourceResolver.ResolvedSource> findOpenDocument(URI resolved) {
        String resolvedUri = resolved.toString();
        String buffered = openDocuments.get(resolvedUri);
        if (buffered == null) {
            return Optional.empty();
        }
        return Optional.of(new SourceResolver.ResolvedSource(resolvedUri, buffered, fileDirectoryOf(resolved)));
    }

    private Optional<SourceResolver.ResolvedSource> findOpenDocumentByPath(URI resolved) {
        for (Map.Entry<String, String> entry : openDocuments.entrySet()) {
            URI openUri = URI.create(entry.getKey());
            if (Objects.equals(openUri.getScheme(), resolved.getScheme())
                    && Objects.equals(openUri.getPath(), resolved.getPath())) {
                return Optional.of(new SourceResolver.ResolvedSource(
                        entry.getKey(), entry.getValue(), fileDirectoryOf(openUri)));
            }
        }
        return Optional.empty();
    }

    private static Optional<SourceResolver.ResolvedSource> findDiskDocument(URI resolved) throws IOException {
        if (!"file".equals(resolved.getScheme())) {
            return Optional.empty();
        }
        Path filePath = Path.of(resolved);
        if (!Files.isRegularFile(filePath)) {
            return Optional.empty();
        }
        return Optional.of(new SourceResolver.ResolvedSource(
                resolved.toString(), Files.readString(filePath), filePath.getParent()));
    }

    private static Path fileDirectoryOf(URI uri) {
        return "file".equals(uri.getScheme()) ? Path.of(uri).getParent() : null;
    }
}
