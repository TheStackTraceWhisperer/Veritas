package grrrrreat.render.viewer;

import grrrrreat.render.HtmlViewer;
import grrrrreat.render.ResourceLoader;
import grrrrreat.render.WebAsset;

import java.util.List;

/**
 * Built-in {@link HtmlViewer} ({@code viewer 'model'}) rendering the raw modeled elements,
 * relationships, hierarchy, and pretty-printed JSON as a scrollable HTML catalog page.
 */
public final class ModelListingViewer implements HtmlViewer {

    private static final String CSS = ResourceLoader.loadUtf8("/grrrrreat/render/model-listing-viewer.css");
    private static final String JS = ResourceLoader.loadUtf8("/grrrrreat/render/model-listing-viewer.js");

    @Override
    public String name() {
        return "model";
    }

    @Override
    public List<WebAsset> assets() {
        return List.of(WebAsset.inlineStylesheet(CSS));
    }

    @Override
    public String renderFunctionJs() {
        return JS;
    }
}
