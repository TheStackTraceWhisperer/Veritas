package grrrrreat.view;

import grrrrreat.model.Relationship;
import grrrrreat.view.style.EdgeStyle;
import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Projected edge in a {@link ResolvedView}, representing either a direct or implied relationship.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record ResolvedEdge(
        String id,
        String sourceId,
        String targetId,
        String kind,
        String label,
        boolean directed,
        boolean implied,
        List<Relationship> sourceRelationships,
        EdgeStyle style,
        @Singular("metadataEntry") Map<String, Object> metadata
) {
    public ResolvedEdge {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(sourceId, "sourceId must not be null");
        Objects.requireNonNull(targetId, "targetId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        label = label == null ? "" : label;
        sourceRelationships = List.copyOf(sourceRelationships == null ? List.of() : sourceRelationships);
        style = style == null ? EdgeStyle.EMPTY : style;
        metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata == null ? Map.of() : metadata));
    }
}
