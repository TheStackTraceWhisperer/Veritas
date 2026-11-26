package grrrrreat.model.vocabulary;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Defines a user-declared kind of relationship within a {@link Vocabulary}.
 */
public final class RelationKind {

    private final String name;
    private final boolean directed;
    private final Set<String> defaultTags;
    private final Map<String, Object> defaultProperties;

    private RelationKind(Builder builder) {
        this.name = Objects.requireNonNull(builder.name, "name must not be null").trim();
        if (this.name.isEmpty()) {
            throw new IllegalArgumentException("RelationKind name must not be blank");
        }
        this.directed = builder.directed;
        this.defaultTags = Collections.unmodifiableSet(new LinkedHashSet<>(builder.defaultTags));
        this.defaultProperties = Collections.unmodifiableMap(new LinkedHashMap<>(builder.defaultProperties));
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    public String name() {
        return name;
    }

    public boolean directed() {
        return directed;
    }

    public Set<String> defaultTags() {
        return defaultTags;
    }

    public Map<String, Object> defaultProperties() {
        return defaultProperties;
    }

    public RelationKind merge(RelationKind other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!this.name.equals(other.name)) {
            throw new IllegalArgumentException("Cannot merge RelationKinds with different names: " + name + " vs " + other.name);
        }
        Builder builder = builder(this.name).directed(other.directed);
        builder.defaultTags.addAll(this.defaultTags);
        builder.defaultTags.addAll(other.defaultTags);
        builder.defaultProperties.putAll(this.defaultProperties);
        builder.defaultProperties.putAll(other.defaultProperties);
        return builder.build();
    }

    public static final class Builder {
        private final String name;
        private boolean directed = true;
        private final Set<String> defaultTags = new LinkedHashSet<>();
        private final Map<String, Object> defaultProperties = new LinkedHashMap<>();

        private Builder(String name) {
            this.name = name;
        }

        public Builder directed(boolean directed) {
            this.directed = directed;
            return this;
        }

        public Builder defaultTags(String... tags) {
            for (String tag : tags) {
                if (tag != null && !tag.isBlank()) {
                    defaultTags.add(tag.trim());
                }
            }
            return this;
        }

        public Builder defaultTags(Iterable<String> tags) {
            for (String tag : tags) {
                if (tag != null && !tag.isBlank()) {
                    defaultTags.add(tag.trim());
                }
            }
            return this;
        }

        public Builder defaultProperty(String key, Object value) {
            if (key != null && !key.isBlank()) {
                defaultProperties.put(key, value);
            }
            return this;
        }

        public Builder defaultProperties(Map<String, ?> properties) {
            if (properties != null) {
                defaultProperties.putAll(properties);
            }
            return this;
        }

        public RelationKind build() {
            return new RelationKind(this);
        }
    }
}
