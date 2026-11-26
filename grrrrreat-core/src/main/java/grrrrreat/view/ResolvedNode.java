package grrrrreat.view;

import grrrrreat.model.Element;
import grrrrreat.view.style.Style;
import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Projected node in a {@link ResolvedView}, referencing the underlying {@link Element}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record ResolvedNode(
        String id,
        Element element,
        String parentNodeId,
        boolean cluster,
        String label,
        String sublabel,
        Style style,
        @Singular("metadataEntry") Map<String, Object> metadata
) {
    public ResolvedNode {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(element, "element must not be null");
        label = label == null ? element.name() : label;
        sublabel = sublabel == null ? "" : sublabel;
        style = style == null ? Style.EMPTY : style;
        metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata == null ? Map.of() : metadata));
    }

    public ResolvedNode withLabel(String newLabel, String newSublabel) {
        return withLabel(newLabel).withSublabel(newSublabel);
    }
}
