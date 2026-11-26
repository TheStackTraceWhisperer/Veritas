package grrrrreat.view.style;

import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Visual style properties for an edge in a {@link grrrrreat.view.ResolvedView}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record EdgeStyle(
        String stroke,
        String color,
        Double strokeWidth,
        Boolean dashed,
        String arrowHead,
        String routing,
        String layout,
        Boolean animated,
        @Singular("extra") Map<String, Object> extras
) {
    public static final EdgeStyle EMPTY = builder().build();

    public EdgeStyle {
        extras = Collections.unmodifiableMap(new LinkedHashMap<>(extras == null ? Map.of() : extras));
    }

    public EdgeStyle merge(EdgeStyle override) {
        if (override == null) {
            return this;
        }
        return builder()
                .stroke(override.stroke != null ? override.stroke : stroke)
                .color(override.color != null ? override.color : color)
                .strokeWidth(override.strokeWidth != null ? override.strokeWidth : strokeWidth)
                .dashed(override.dashed != null ? override.dashed : dashed)
                .arrowHead(override.arrowHead != null ? override.arrowHead : arrowHead)
                .routing(override.routing != null ? override.routing : routing)
                .layout(override.layout != null ? override.layout : layout)
                .animated(override.animated != null ? override.animated : animated)
                .extras(extras)
                .extras(override.extras)
                .build();
    }
}
