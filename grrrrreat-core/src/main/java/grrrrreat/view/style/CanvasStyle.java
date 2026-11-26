package grrrrreat.view.style;

import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Canvas-level styling for a {@link grrrrreat.view.ResolvedView}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record CanvasStyle(
        String background,
        String font,
        @Singular("extra") Map<String, Object> extras
) {
    public static final CanvasStyle DEFAULT = builder()
            .background("#ffffff")
            .font("Inter, system-ui, -apple-system, sans-serif")
            .build();

    public CanvasStyle {
        extras = Collections.unmodifiableMap(new LinkedHashMap<>(extras == null ? Map.of() : extras));
    }

    public CanvasStyle merge(CanvasStyle override) {
        if (override == null) {
            return this;
        }
        return builder()
                .background(override.background != null ? override.background : background)
                .font(override.font != null ? override.font : font)
                .extras(extras)
                .extras(override.extras)
                .build();
    }
}
