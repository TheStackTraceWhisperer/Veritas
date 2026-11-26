package grrrrreat.model.vocabulary;

import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Defines a user-declared kind of relationship within a {@link Vocabulary}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record RelationKind(
        String name,
        boolean directed,
        @Singular Set<String> defaultTags,
        @Singular("defaultProperty") Map<String, Object> defaultProperties
) {
    public RelationKind {
        name = Objects.requireNonNull(name, "name must not be null").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("RelationKind name must not be blank");
        }
        defaultTags = normalizeTags(defaultTags);
        defaultProperties = Collections.unmodifiableMap(
                new LinkedHashMap<>(defaultProperties == null ? Map.of() : defaultProperties));
    }

    public static Builder builder(String name) {
        return new Builder().name(name);
    }

    public RelationKind merge(RelationKind other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!name.equals(other.name)) {
            throw new IllegalArgumentException(
                    "Cannot merge RelationKinds with different names: " + name + " vs " + other.name);
        }
        return builder(name)
                .directed(other.directed)
                .defaultTags(defaultTags)
                .defaultTags(other.defaultTags)
                .defaultProperties(defaultProperties)
                .defaultProperties(other.defaultProperties)
                .build();
    }

    private static Set<String> normalizeTags(Set<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                normalized.add(tag.trim());
            }
        }
        return Collections.unmodifiableSet(normalized);
    }

    public static class Builder {
        private boolean directed = true;
    }
}
