package grrrrreat.render.viewer;

import grrrrreat.render.HtmlViewer;
import grrrrreat.render.ResourceLoader;
import grrrrreat.render.WebAsset;

import java.util.List;

/**
 * Built-in {@link HtmlViewer} powered by ELK.js ({@code 0.13.0} via jsDelivr CDN)
 * rendering hierarchical clustered architecture &amp; graph diagrams to interactive SVG in the browser,
 * with optional animated edge flow lines.
 */
public final class ElkGraphViewer implements HtmlViewer {

    public static final String CDN_URL = "https://cdn.jsdelivr.net/npm/elkjs@0.13.0/lib/elk.bundled.js";

    private static final String CSS = ResourceLoader.loadUtf8("/grrrrreat/render/elk-viewer.css");
    private static final String JS = ResourceLoader.loadUtf8("/grrrrreat/render/elk-viewer.js")
            .replace("{{ELK_CDN_URL}}", CDN_URL);

    @Override
    public String name() {
        return "elk";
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
