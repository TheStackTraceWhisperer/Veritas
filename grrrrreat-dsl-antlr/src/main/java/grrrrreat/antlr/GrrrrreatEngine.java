package grrrrreat.antlr;

import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.render.HtmlRenderer;
import grrrrreat.render.HtmlViewer;
import grrrrreat.render.viewer.ElkGraphViewer;
import grrrrreat.render.viewer.ModelListingViewer;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure Java engine facade for compiling {@code .grr} ANTLR4 model and visualization files
 * and rendering interactive HTML outputs.
 */
public final class GrrrrreatEngine {

    private final GrrrrreatCompiler compiler;
    private final HtmlRenderer htmlRenderer;

    private GrrrrreatEngine(Builder builder) {
        Map<String, HtmlViewer> viewers = new LinkedHashMap<>();
        ElkGraphViewer elkViewer = new ElkGraphViewer();
        ModelListingViewer modelViewer = new ModelListingViewer();
        viewers.put(elkViewer.name().toLowerCase(Locale.ROOT), elkViewer);
        viewers.put(modelViewer.name().toLowerCase(Locale.ROOT), modelViewer);
        viewers.putAll(builder.customViewers);
        this.htmlRenderer = new HtmlRenderer(viewers, builder.defaultViewer);
        this.compiler = new GrrrrreatCompiler(viewers.keySet());
    }

    public static GrrrrreatEngine createDefault() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public DocumentAnalysis analyze(Path file) throws IOException {
        Path absolutePath = file.toAbsolutePath().normalize();
        return compiler.analyze(
                Files.readString(absolutePath),
                absolutePath.toString(),
                SourceResolver.fileSystem(absolutePath.getParent())
        );
    }

    public DocumentAnalysis analyze(String source, String sourceName, SourceResolver resolver) {
        return compiler.analyze(source, sourceName, resolver);
    }

    public Model loadModel(Path file) throws IOException {
        DocumentAnalysis analysis = analyze(file);
        requireNoErrors(analysis, file.toString());
        if (analysis.model() == null) {
            throw new ModelDslException("File did not declare a model: " + file);
        }
        return analysis.model();
    }

    public ViewSet loadViews(Path file, Model model) throws IOException {
        Path absolutePath = file.toAbsolutePath().normalize();
        DocumentAnalysis analysis = compiler.analyze(
                Files.readString(absolutePath),
                absolutePath.toString(),
                SourceResolver.fileSystem(absolutePath.getParent()),
                model
        );
        requireNoErrors(analysis, file.toString());
        if (analysis.viewSet() == null) {
            throw new ModelDslException("File did not declare any views: " + file);
        }
        return analysis.viewSet();
    }

    public String renderHtml(ResolvedView view) {
        return htmlRenderer.render(view);
    }

    public String renderHtml(ViewSet viewSet) {
        return htmlRenderer.renderBundle(viewSet);
    }

    public Path renderHtml(ViewSet viewSet, Path outputFile) throws IOException {
        Objects.requireNonNull(outputFile, "outputFile must not be null");
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }
        Files.writeString(outputFile, renderHtml(viewSet));
        return outputFile;
    }

    public Set<String> supportedViewers() {
        return htmlRenderer.supportedViewers();
    }

    private static void requireNoErrors(DocumentAnalysis analysis, String sourceLabel) {
        if (!analysis.hasErrors()) {
            return;
        }
        String summary = String.join("\n", analysis.diagnostics().stream()
                .filter(diagnostic -> diagnostic.severity() == ValidationIssue.Severity.ERROR)
                .map(diagnostic -> {
                    String location = diagnostic.span() != null
                            ? diagnostic.span().startLine() + ":" + diagnostic.span().startColumn() + " "
                            : "";
                    return "- " + location + "[" + diagnostic.code() + "] " + diagnostic.message();
                })
                .toList());
        throw new ModelDslException("Failed compiling '" + sourceLabel + "':\n" + summary);
    }

    public static final class Builder {
        private final Map<String, HtmlViewer> customViewers = new LinkedHashMap<>();
        private String defaultViewer = ResolvedView.DEFAULT_VIEWER;

        public Builder registerViewer(HtmlViewer viewer) {
            if (viewer != null) {
                customViewers.put(viewer.name().toLowerCase(Locale.ROOT), viewer);
            }
            return this;
        }

        public Builder defaultViewer(String viewerName) {
            if (viewerName != null && !viewerName.isBlank()) {
                this.defaultViewer = viewerName.trim().toLowerCase(Locale.ROOT);
            }
            return this;
        }

        public GrrrrreatEngine build() {
            return new GrrrrreatEngine(this);
        }
    }
}
