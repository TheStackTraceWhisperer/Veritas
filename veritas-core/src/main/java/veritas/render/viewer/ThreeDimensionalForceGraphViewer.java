package veritas.render.viewer;

import veritas.render.HtmlViewer;
import veritas.render.ResourceLoader;
import veritas.render.WebAsset;

import java.util.List;

/**
 * Built-in {@link HtmlViewer} ({@code viewer = force3d}) powered by {@code 3d-force-graph}
 * ({@code 1.77.0} via jsDelivr CDN) rendering interactive WebGL 3D force-directed topologies
 * with switchable Z-axis dimensional stratification and animated flow particles.
 */
public final class ThreeDimensionalForceGraphViewer implements HtmlViewer {

    public static final String THREE_CDN_URL = "https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.min.js";
    public static final String CDN_URL = "https://cdn.jsdelivr.net/npm/3d-force-graph@1.77.0/dist/3d-force-graph.min.js";

    private static final String CSS = ResourceLoader.loadUtf8("/veritas/render/force3d-viewer.css");
    private static final String JS = ResourceLoader.loadUtf8("/veritas/render/force3d-viewer.js")
            .replace("{{FORCE3D_CDN_URL}}", CDN_URL);

    @Override
    public String name() {
        return "force3d";
    }

    @Override
    public List<WebAsset> assets() {
        return List.of(
                WebAsset.cdnScript(THREE_CDN_URL),
                WebAsset.cdnScript(CDN_URL),
                WebAsset.inlineStylesheet(CSS)
        );
    }

    @Override
    public String renderFunctionJs() {
        return JS;
    }
}
