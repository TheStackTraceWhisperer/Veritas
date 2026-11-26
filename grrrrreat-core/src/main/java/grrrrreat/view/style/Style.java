package grrrrreat.view.style;

import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Visual style properties for a node or cluster in a {@link grrrrreat.view.ResolvedView}.
 * Null fields mean "unset" and are inherited during style cascading.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record Style(
        String shape,
        String fill,
        String stroke,
        String color,
        Double strokeWidth,
        Boolean dashed,
        String badge,
        String icon,
        Integer fontSize,
        @Singular("extra") Map<String, Object> extras
) {
    public static final Style EMPTY = builder().build();

    public Style {
        extras = Collections.unmodifiableMap(new LinkedHashMap<>(extras == null ? Map.of() : extras));
    }

    public Style merge(Style override) {
        if (override == null) {
            return this;
        }
        return builder()
                .shape(override.shape != null ? override.shape : shape)
                .fill(override.fill != null ? override.fill : fill)
                .stroke(override.stroke != null ? override.stroke : stroke)
                .color(override.color != null ? override.color : color)
                .strokeWidth(override.strokeWidth != null ? override.strokeWidth : strokeWidth)
                .dashed(override.dashed != null ? override.dashed : dashed)
                .badge(override.badge != null ? override.badge : badge)
                .icon(override.icon != null ? override.icon : icon)
                .fontSize(override.fontSize != null ? override.fontSize : fontSize)
                .extras(extras)
                .extras(override.extras)
                .build();
    }
}
