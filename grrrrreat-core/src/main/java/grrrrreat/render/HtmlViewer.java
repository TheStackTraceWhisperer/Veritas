package grrrrreat.render;

import java.util.List;

/**
 * Pluggable browser-side HTML/CSS/JS visualization renderer.
 * Views select a viewer by name (e.g. {@code viewer 'elk'} or a custom registered viewer).
 */
public interface HtmlViewer {

    String name();

    default List<WebAsset> assets() {
        return List.of();
    }

    /**
     * JavaScript expression evaluating to {@code async (containerEl, viewData, helpers) => { ... }}
     * where {@code helpers} provides {@code { selectElement(id), escapeHtml(s), fit(), renderIconHtml(icon) }}.
     */
    String renderFunctionJs();
}
