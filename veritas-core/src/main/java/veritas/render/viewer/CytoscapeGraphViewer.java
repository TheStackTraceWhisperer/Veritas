package veritas.render.viewer;

import veritas.render.HtmlViewer;
import veritas.render.ResourceLoader;
import veritas.render.WebAsset;

import java.util.List;

/**
 * Built-in {@link HtmlViewer} ({@code viewer = cytoscape}) powered by Cytoscape.js ({@code 3.30.4} via jsDelivr CDN)
 * rendering live nested compound clusters with neighborhood spotlight and switchable layout algorithms.
 */
public final class CytoscapeGraphViewer implements HtmlViewer {

    public static final String CDN_URL = "https://cdn.jsdelivr.net/npm/cytoscape@3.30.4/dist/cytoscape.min.js";

    private static final String CSS = ResourceLoader.loadUtf8("/veritas/render/cytoscape-viewer.css");
    private static final String JS = ResourceLoader.loadUtf8("/veritas/render/cytoscape-viewer.js")
            .replace("{{CYTOSCAPE_CDN_URL}}", CDN_URL);

    @Override
    public String name() {
        return "cytoscape";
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
