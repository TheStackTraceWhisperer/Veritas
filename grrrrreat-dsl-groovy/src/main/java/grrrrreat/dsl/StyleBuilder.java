package grrrrreat.dsl;

import grrrrreat.view.Style;

import java.util.Map;

/**
 * Groovy DSL builder for node {@link Style} properties.
 */
public final class StyleBuilder {

    private final Style.Builder builder = Style.builder();

    public void shape(String shape) {
        builder.shape(shape);
    }

    public void fill(String fill) {
        builder.fill(fill);
    }

    public void stroke(String stroke) {
        builder.stroke(stroke);
    }

    public void color(String color) {
        builder.color(color);
    }

    public void strokeWidth(Number width) {
        if (width != null) {
            builder.strokeWidth(width.doubleValue());
        }
    }

    public void dashed(boolean dashed) {
        builder.dashed(dashed);
    }

    public void badge(String badge) {
        builder.badge(badge);
    }

    public void icon(String icon) {
        builder.icon(icon);
    }

    public void fontSize(Number size) {
        if (size != null) {
            builder.fontSize(size.intValue());
        }
    }

    public void extra(Map<String, Object> extra) {
        builder.extra(extra);
    }

    public Style build() {
        return builder.build();
    }
}
