package veritas.render;

import veritas.model.ModelDslException;
import veritas.render.viewer.CytoscapeGraphViewer;
import veritas.render.viewer.ElkGraphViewer;
import veritas.render.viewer.ForceDirectedGraphViewer;
import veritas.render.viewer.ModelListingViewer;
import veritas.render.viewer.ThreeDimensionalForceGraphViewer;
import veritas.view.ResolvedView;
import veritas.view.ViewSet;
import veritas.view.style.CanvasStyle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Renders a single {@link ResolvedView} or a full {@link ViewSet} as a self-contained HTML5/CSS/JS
 * explorer page powered by pluggable {@link HtmlViewer}s (defaulting to {@link ElkGraphViewer} and {@link ModelListingViewer}).
 */
public final class HtmlRenderer {

    public static final String FONT_AWESOME_CSS_URL =
            "https://cdn.jsdelivr.net/npm/@fortawesome/fontawesome-free@6.7.2/css/all.min.css";

    private static final List<String> ICON_STYLESHEET_KEYS =
            List.of("iconFont", "iconFonts", "iconFontUrl", "iconStylesheet");
    private static final String SHELL_TEMPLATE = ResourceLoader.loadUtf8("/veritas/render/shell.html");

    private final Map<String, HtmlViewer> viewers;
    private final String defaultViewerName;

    public HtmlRenderer() {
        this(defaultViewers(), ResolvedView.DEFAULT_VIEWER);
    }

    public static Map<String, HtmlViewer> defaultViewers() {
        Map<String, HtmlViewer> defaults = new LinkedHashMap<>();
        defaults.put("elk", new ElkGraphViewer());
        defaults.put("force", new ForceDirectedGraphViewer());
        defaults.put("cytoscape", new CytoscapeGraphViewer());
        defaults.put("force3d", new ThreeDimensionalForceGraphViewer());
        defaults.put("model", new ModelListingViewer());
        return Collections.unmodifiableMap(defaults);
    }

    public HtmlRenderer(Map<String, HtmlViewer> viewers, String defaultViewerName) {
        Objects.requireNonNull(viewers, "viewers must not be null");
        Map<String, HtmlViewer> normalized = new LinkedHashMap<>();
        viewers.forEach((key, viewer) -> normalized.put(key.toLowerCase(Locale.ROOT), viewer));
        this.viewers = Collections.unmodifiableMap(normalized);
        this.defaultViewerName = (defaultViewerName == null || defaultViewerName.isBlank())
                ? ResolvedView.DEFAULT_VIEWER
                : defaultViewerName.toLowerCase(Locale.ROOT);
    }

    public Set<String> supportedViewers() {
        return viewers.keySet();
    }

    public String render(ResolvedView view) {
        Objects.requireNonNull(view, "view must not be null");
        return renderViews(view.title(), List.of(view), false);
    }

    public String renderBundle(ViewSet viewSet) {
        Objects.requireNonNull(viewSet, "viewSet must not be null");
        return renderViews(viewSet.model().name(), viewSet.all(), true);
    }

    private String renderViews(String pageTitle, Collection<ResolvedView> views, boolean showSidebar) {
        Map<String, HtmlViewer> activeViewers = new LinkedHashMap<>();
        List<ResolvedView> normalizedViews = new ArrayList<>(views.size());
        for (ResolvedView view : views) {
            HtmlViewer viewer = resolveViewer(view);
            activeViewers.put(viewer.name().toLowerCase(Locale.ROOT), viewer);
            normalizedViews.add(normalizeView(view, viewer));
        }
        return populateShellTemplate(pageTitle, showSidebar, activeViewers.values(), normalizedViews);
    }

    private static ResolvedView normalizeView(ResolvedView view, HtmlViewer viewer) {
        if (viewer.name().equalsIgnoreCase(view.viewer())) {
            return view;
        }
        return new ResolvedView(
                view.key(), view.title(), view.description(), viewer.name(), view.animateEdges(),
                view.layout(), view.canvas(), view.nodes(), view.edges(), view.extensions());
    }

    private static String populateShellTemplate(
            String pageTitle,
            boolean showSidebar,
            Collection<HtmlViewer> activeViewers,
            List<ResolvedView> normalizedViews
    ) {
        String initialKeyJson = normalizedViews.isEmpty()
                ? "null"
                : JsonSerializer.quote(normalizedViews.getFirst().key());
        return SHELL_TEMPLATE
                .replace("{{TITLE}}", escapeHtml(pageTitle))
                .replace("{{ASSETS}}", renderAssets(activeViewers, normalizedViews))
                .replace("{{BODY_CLASS}}", showSidebar ? "with-sidebar" : "single-view")
                .replace("{{VIEW_COUNT}}", String.valueOf(normalizedViews.size()))
                .replace("{{VIEW_BUTTONS}}", renderViewButtons(normalizedViews))
                .replace("{{VIEW_DATA}}", JsonSerializer.serializeViewMap(normalizedViews))
                .replace("{{VIEWERS}}", renderViewerRegistry(activeViewers))
                .replace("{{INITIAL_KEY}}", initialKeyJson);
    }

    private HtmlViewer resolveViewer(ResolvedView view) {
        String requested = view.viewer() != null ? view.viewer().toLowerCase(Locale.ROOT) : defaultViewerName;
        HtmlViewer viewer = viewers.get(requested);
        if (viewer == null && ResolvedView.DEFAULT_VIEWER.equals(requested)) {
            viewer = viewers.get(defaultViewerName);
        }
        if (viewer == null) {
            throw new ModelDslException("Unknown HtmlViewer '" + requested + "' for view '" + view.key()
                    + "'. Registered viewers: " + viewers.keySet());
        }
        return viewer;
    }

    private static String renderAssets(
            Collection<HtmlViewer> activeViewers,
            List<ResolvedView> normalizedViews
    ) {
        Set<WebAsset> assetSet = collectWebAssets(activeViewers, normalizedViews);
        StringBuilder builder = new StringBuilder();
        for (WebAsset asset : assetSet) {
            builder.append("  ").append(asset.toHtmlTag()).append('\n');
        }
        return builder.toString();
    }

    private static Set<WebAsset> collectWebAssets(
            Collection<HtmlViewer> activeViewers,
            List<ResolvedView> normalizedViews
    ) {
        Set<WebAsset> assetSet = new LinkedHashSet<>();
        assetSet.add(WebAsset.cdnStylesheet(FONT_AWESOME_CSS_URL));
        for (ResolvedView view : normalizedViews) {
            addCanvasIconStylesheets(view, assetSet);
        }
        for (HtmlViewer viewer : activeViewers) {
            if (viewer.assets() != null) {
                assetSet.addAll(viewer.assets());
            }
        }
        return assetSet;
    }

    private static void addCanvasIconStylesheets(ResolvedView view, Set<WebAsset> assetSet) {
        CanvasStyle canvas = view.canvas();
        if (canvas == null || canvas.extras().isEmpty()) {
            return;
        }
        for (String key : ICON_STYLESHEET_KEYS) {
            addStylesheetValue(canvas.extras().get(key), assetSet);
        }
    }

    private static void addStylesheetValue(Object value, Set<WebAsset> assetSet) {
        if (value instanceof String url && !url.isBlank()) {
            assetSet.add(WebAsset.cdnStylesheet(url.trim()));
        } else if (value instanceof Collection<?> entries) {
            for (Object entry : entries) {
                addStylesheetValue(entry, assetSet);
            }
        }
    }

    private static String renderViewerRegistry(Collection<HtmlViewer> activeViewers) {
        StringBuilder builder = new StringBuilder("{\n");
        int index = 0;
        for (HtmlViewer viewer : activeViewers) {
            if (index++ > 0) {
                builder.append(",\n");
            }
            String renderFunctionScript = viewer.renderFunctionJs().replace("</script", "<\\/script");
            builder.append("    ").append(JsonSerializer.quote(viewer.name())).append(": ").append(renderFunctionScript);
        }
        builder.append("\n  }");
        return builder.toString();
    }

    private static String renderViewButtons(List<ResolvedView> views) {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < views.size(); index++) {
            ResolvedView view = views.get(index);
            String activeClass = index == 0 ? " active" : "";
            builder.append("    <button class=\"view-btn").append(activeClass)
                    .append("\" data-view-key=\"").append(escapeAttribute(view.key())).append("\">")
                    .append("<span class=\"view-title\">").append(escapeHtml(view.title())).append("</span>")
                    .append("<span class=\"view-meta\">").append(view.nodes().size()).append(" nodes · ")
                    .append(view.edges().size()).append(" edges</span>")
                    .append("</button>\n");
        }
        return builder.toString();
    }

    private static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String escapeAttribute(String text) {
        return escapeHtml(text).replace("\"", "&quot;").replace("'", "&#39;");
    }
}
