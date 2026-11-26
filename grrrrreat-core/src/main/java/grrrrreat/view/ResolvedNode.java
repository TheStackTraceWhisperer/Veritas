package grrrrreat.view;

import grrrrreat.model.Element;
import grrrrreat.view.style.Style;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Projected node in a {@link ResolvedView}, referencing the underlying {@link Element}.
 */
public final class ResolvedNode {

    private final String id;
    private final Element element;
    private final String parentNodeId;
    private final boolean cluster;
    private final String label;
    private final String sublabel;
    private final Style style;
    private final Map<String, Object> metadata;

    public ResolvedNode(
            String id,
            Element element,
            String parentNodeId,
            boolean cluster,
            String label,
            String sublabel,
            Style style,
            Map<String, Object> metadata
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.element = Objects.requireNonNull(element, "element must not be null");
        this.parentNodeId = parentNodeId;
        this.cluster = cluster;
        this.label = label == null ? element.name() : label;
        this.sublabel = sublabel == null ? "" : sublabel;
        this.style = style == null ? Style.EMPTY : style;
        this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata == null ? Map.of() : metadata));
    }

    public String id() {
        return id;
    }

    public Element element() {
        return element;
    }

    public String parentNodeId() {
        return parentNodeId;
    }

    public boolean cluster() {
        return cluster;
    }

    public String label() {
        return label;
    }

    public String sublabel() {
        return sublabel;
    }

    public Style style() {
        return style;
    }

    public Map<String, Object> metadata() {
        return metadata;
    }

    public ResolvedNode withStyle(Style newStyle) {
        return new ResolvedNode(id, element, parentNodeId, cluster, label, sublabel, newStyle, metadata);
    }

    public ResolvedNode withLabel(String newLabel, String newSublabel) {
        return new ResolvedNode(id, element, parentNodeId, cluster, newLabel, newSublabel, style, metadata);
    }
}
