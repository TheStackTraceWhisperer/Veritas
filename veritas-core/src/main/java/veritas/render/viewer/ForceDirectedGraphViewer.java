package veritas.render.viewer;

import veritas.render.HtmlViewer;
import veritas.render.ResourceLoader;
import veritas.render.WebAsset;

import java.util.List;

/**
 * Built-in {@link HtmlViewer} ({@code viewer = force}) powered by D3.js ({@code 7.9.0} via jsDelivr CDN)
 * rendering an interactive 2D force-directed graph with live multi-dimensional grouping hulls,
 * node drag-to-pin physics, Font Awesome icons, and animated flow edges.
 */
public final class ForceDirectedGraphViewer implements HtmlViewer {

    public static final String CDN_URL = "https://cdn.jsdelivr.net/npm/d3@7.9.0/dist/d3.min.js";

    private static final String CSS = ResourceLoader.loadUtf8("/veritas/render/d3-force-viewer.css");
    private static final String JS = ResourceLoader.loadUtf8("/veritas/render/d3-force-viewer.js")
            .replace("{{D3_CDN_URL}}", CDN_URL);

    @Override
    public String name() {
        return "force";
    }

    @Override
    public List<WebAsset> assets() {
        return List.of(
                WebAsset.cdnScript(CDN_URL),
                WebAsset.inlineStylesheet(CSS)
        );
    }

    @Override
    public String renderFunctionJs() {
        return JS;
    }
}
