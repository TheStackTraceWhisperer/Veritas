package grrrrreat.model;

import grrrrreat.model.validation.SourceSpan;
import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A relationship connecting two {@link Element}s in a {@link Model}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record Relationship(
        String id,
        Element source,
        Element target,
        String kind,
        String label,
        boolean directed,
        @Singular Set<String> tags,
        @Singular Map<String, Object> properties,
        SourceSpan sourceSpan
) {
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

    public Relationship {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(source, "source must not be null");
        Objects.requireNonNull(target, "target must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        label = label == null ? "" : label;
        tags = Collections.unmodifiableSet(new LinkedHashSet<>(tags == null ? Set.of() : tags));
        properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties == null ? Map.of() : properties));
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
