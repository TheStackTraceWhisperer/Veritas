package grrrrreat.model;

import grrrrreat.model.validation.SourceSpan;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A relationship connecting two {@link Element}s in a {@link Model}.
 */
public final class Relationship {

    private final String id;
    private final Element source;
    private final Element target;
    private final String kind;
    private final String label;
    private final boolean directed;
    private final Set<String> tags;
    private final Map<String, Object> properties;
    private final SourceSpan sourceSpan;

    public Relationship(
            String id,
            Element source,
            Element target,
            String kind,
            String label,
            boolean directed,
            Set<String> tags,
            Map<String, Object> properties
    ) {
        this(id, source, target, kind, label, directed, tags, properties, null);
    }

    public Relationship(
            String id,
            Element source,
            Element target,
            String kind,
            String label,
            boolean directed,
            Set<String> tags,
            Map<String, Object> properties,
            SourceSpan sourceSpan
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.source = Objects.requireNonNull(source, "source must not be null");
        this.target = Objects.requireNonNull(target, "target must not be null");
        this.kind = Objects.requireNonNull(kind, "kind must not be null");
        this.label = label == null ? "" : label;
        this.directed = directed;
        this.tags = Collections.unmodifiableSet(new LinkedHashSet<>(tags == null ? Set.of() : tags));
        this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties == null ? Map.of() : properties));
        this.sourceSpan = sourceSpan;
    }

    public SourceSpan sourceSpan() {
        return sourceSpan;
    }

    public String id() {
        return id;
    }

    public Element source() {
        return source;
    }

    public Element target() {
        return target;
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

    public Set<String> tags() {
        return tags;
    }

    public Map<String, Object> properties() {
        return properties;
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }

    public Object property(String key) {
        return properties.get(key);
    }

    @Override
    public String toString() {
        return source.id() + " -[" + kind + (label.isEmpty() ? "" : ": " + label) + "]-> " + target.id();
    }
}
