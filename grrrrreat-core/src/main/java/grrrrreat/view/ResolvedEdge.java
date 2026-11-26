package grrrrreat.view;

import grrrrreat.model.Relationship;
import grrrrreat.view.style.EdgeStyle;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Projected edge in a {@link ResolvedView}, representing either a direct or implied relationship.
 */
public final class ResolvedEdge {

    private final String id;
    private final String sourceId;
    private final String targetId;
    private final String kind;
    private final String label;
    private final boolean directed;
    private final boolean implied;
    private final List<Relationship> sourceRelationships;
    private final EdgeStyle style;
    private final Map<String, Object> metadata;

    public ResolvedEdge(
            String id,
            String sourceId,
            String targetId,
            String kind,
            String label,
            boolean directed,
            boolean implied,
            List<Relationship> sourceRelationships,
            EdgeStyle style,
            Map<String, Object> metadata
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.sourceId = Objects.requireNonNull(sourceId, "sourceId must not be null");
        this.targetId = Objects.requireNonNull(targetId, "targetId must not be null");
        this.kind = Objects.requireNonNull(kind, "kind must not be null");
        this.label = label == null ? "" : label;
        this.directed = directed;
        this.implied = implied;
        this.sourceRelationships = List.copyOf(sourceRelationships == null ? List.of() : sourceRelationships);
        this.style = style == null ? EdgeStyle.EMPTY : style;
        this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata == null ? Map.of() : metadata));
    }

    public String id() {
        return id;
    }

    public String sourceId() {
        return sourceId;
    }

    public String targetId() {
        return targetId;
    }

    public String kind() {
        return kind;
    }

    public String label() {
        return label;
    }

    public boolean directed() {
        return directed;
    }

    public boolean implied() {
        return implied;
    }

    public List<Relationship> sourceRelationships() {
        return sourceRelationships;
    }

    public EdgeStyle style() {
        return style;
    }

    public Map<String, Object> metadata() {
        return metadata;
    }

    public ResolvedEdge withStyle(EdgeStyle newStyle) {
        return new ResolvedEdge(id, sourceId, targetId, kind, label, directed, implied, sourceRelationships, newStyle, metadata);
    }

    public ResolvedEdge withLabel(String newLabel) {
        return new ResolvedEdge(id, sourceId, targetId, kind, newLabel, directed, implied, sourceRelationships, style, metadata);
    }
}
