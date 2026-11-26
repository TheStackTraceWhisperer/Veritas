package grrrrreat;

import grrrrreat.dsl.DriverDsl;
import grrrrreat.dsl.ModelDsl;
import grrrrreat.dsl.ViewDsl;
import grrrrreat.ext.ModelExtension;
import grrrrreat.ext.ViewExtension;
import grrrrreat.ext.ViewTransform;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Vocabulary;
import grrrrreat.render.ElkGraphViewer;
import grrrrreat.render.HtmlRenderer;
import grrrrreat.render.HtmlViewer;
import grrrrreat.render.ModelListingViewer;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Primary Java library-first entry point for loading Groovy models, visualization scripts,
 * and driver scripts, registering extensions/transforms/viewers, and rendering HTML/CSS/JS outputs.
 */
public final class GrrrrreatEngine {

    private final List<ModelExtension> modelExtensions;
    private final List<ViewExtension> viewExtensions;
    private final List<ViewTransform> globalTransforms;
    private final HtmlRenderer htmlRenderer;

    private GrrrrreatEngine(Builder builder) {
        this.modelExtensions = List.copyOf(builder.modelExtensions);
        this.viewExtensions = List.copyOf(builder.viewExtensions);
        this.globalTransforms = List.copyOf(builder.globalTransforms);

        Map<String, HtmlViewer> viewers = new LinkedHashMap<>();
        ElkGraphViewer elk = new ElkGraphViewer();
        ModelListingViewer modelViewer = new ModelListingViewer();
        viewers.put(elk.name().toLowerCase(Locale.ROOT), elk);
        viewers.put(modelViewer.name().toLowerCase(Locale.ROOT), modelViewer);
        viewers.putAll(builder.customViewers);

        this.htmlRenderer = new HtmlRenderer(viewers, builder.defaultViewer);
    }

    public static GrrrrreatEngine createDefault() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public Vocabulary loadVocabulary(Path file) {
        return ModelDsl.loadVocabulary(file, modelExtensions);
    }

    public Vocabulary loadVocabulary(String groovySource) {
        return ModelDsl.loadVocabulary(groovySource, null, modelExtensions);
    }

    public Model loadModel(Path file) {
        return ModelDsl.loadModel(file, modelExtensions);
    }

    public Model loadModel(String groovySource) {
        return ModelDsl.loadModel(groovySource, null, modelExtensions);
    }

    public ViewSet loadViews(Path file, Model model) {
        return ViewDsl.loadViews(file, model, viewExtensions, globalTransforms);
    }

    public ViewSet loadViews(String groovySource, Model model) {
        return ViewDsl.loadViews(groovySource, model, null, viewExtensions, globalTransforms);
    }

    public DriverDsl.DriverResult runDriver(Path driverScript) {
        return DriverDsl.run(this, driverScript, null);
    }

    public DriverDsl.DriverResult runDriver(Path driverScript, Path outputBaseDir) {
        return DriverDsl.run(this, driverScript, outputBaseDir);
    }

    public DriverDsl.DriverResult runDriver(String groovySource, Path inputBaseDir, Path outputBaseDir) {
        return DriverDsl.run(this, groovySource, inputBaseDir, outputBaseDir);
    }

    public String renderHtml(ResolvedView view) {
        return htmlRenderer.render(view);
    }

    public Path renderHtml(ResolvedView view, Path outputFile) {
        Objects.requireNonNull(outputFile, "outputFile must not be null");
        return writeHtml(outputFile, renderHtml(view));
    }

    public String renderHtml(ViewSet viewSet) {
        return htmlRenderer.renderBundle(viewSet);
    }

    public Path renderHtml(ViewSet viewSet, Path outputFile) {
        Objects.requireNonNull(outputFile, "outputFile must not be null");
        return writeHtml(outputFile, renderHtml(viewSet));
    }

    public Set<String> supportedViewers() {
        return htmlRenderer.supportedViewers();
    }

    private Path writeHtml(Path outputFile, String html) {
        try {
            if (outputFile.getParent() != null) {
                Files.createDirectories(outputFile.getParent());
            }
            Files.writeString(outputFile, html);
            return outputFile;
        } catch (IOException e) {
            throw new ModelDslException("Failed writing HTML output to " + outputFile, e);
        }
    }

    public static final class Builder {
        private final List<ModelExtension> modelExtensions = new ArrayList<>();
        private final List<ViewExtension> viewExtensions = new ArrayList<>();
        private final List<ViewTransform> globalTransforms = new ArrayList<>();
        private final Map<String, HtmlViewer> customViewers = new LinkedHashMap<>();
        private String defaultViewer = ResolvedView.DEFAULT_VIEWER;

        public Builder registerExtension(ModelExtension extension) {
            if (extension != null) {
                modelExtensions.add(extension);
            }
            return this;
        }

        public Builder registerViewExtension(ViewExtension extension) {
            if (extension != null) {
                viewExtensions.add(extension);
            }
            return this;
        }

        public Builder registerTransform(ViewTransform transform) {
            if (transform != null) {
                globalTransforms.add(transform);
            }
            return this;
        }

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
