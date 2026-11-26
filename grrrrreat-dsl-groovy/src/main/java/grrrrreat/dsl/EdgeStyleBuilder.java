package grrrrreat.dsl;

import grrrrreat.view.EdgeStyle;

import java.util.Map;

/**
 * Groovy DSL builder for edge {@link EdgeStyle} properties.
 */
public final class EdgeStyleBuilder {

    private final EdgeStyle.Builder builder = EdgeStyle.builder();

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

    public void arrowHead(String arrowHead) {
        builder.arrowHead(arrowHead);
    }

    public void routing(String routing) {
        builder.routing(routing);
    }

    public void animated(boolean animated) {
        builder.animated(animated);
    }

    public void extra(Map<String, Object> extra) {
        builder.extra(extra);
    }

    public EdgeStyle build() {
        return builder.build();
    }
}
