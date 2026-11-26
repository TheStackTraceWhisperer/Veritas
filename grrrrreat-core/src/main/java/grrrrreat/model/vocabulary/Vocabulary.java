package grrrrreat.model.vocabulary;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * A composable domain vocabulary defining allowed {@link ElementKind}s and {@link RelationKind}s.
 * When empty (no kinds registered), ad-hoc kinds are allowed by default unless explicitly disabled.
 * Once any kind is registered, unknown kinds are rejected unless {@code allowAdHocKinds} is enabled.
 */
public final class Vocabulary {

    private final String name;
    private final Map<String, ElementKind> elementKinds;
    private final Map<String, RelationKind> relationKinds;
    private final boolean allowAdHocKinds;

    private Vocabulary(Builder builder) {
        this.name = builder.name == null || builder.name.isBlank() ? "default" : builder.name.trim();
        this.elementKinds = Collections.unmodifiableMap(new LinkedHashMap<>(builder.elementKinds));
        this.relationKinds = Collections.unmodifiableMap(new LinkedHashMap<>(builder.relationKinds));
        if (builder.allowAdHocExplicit != null) {
            this.allowAdHocKinds = builder.allowAdHocExplicit;
        } else {
            this.allowAdHocKinds = this.elementKinds.isEmpty() && this.relationKinds.isEmpty();
        }
    }

    public static Vocabulary empty() {
        return builder("ad-hoc").allowAdHocKinds(true).build();
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    public String name() {
        return name;
    }

    public Map<String, ElementKind> elementKinds() {
        return elementKinds;
    }

    public Map<String, RelationKind> relationKinds() {
        return relationKinds;
    }

    public boolean allowAdHocKinds() {
        return allowAdHocKinds;
    }

    public Optional<ElementKind> findElementKind(String name) {
        return Optional.ofNullable(elementKinds.get(name));
    }

    public Optional<RelationKind> findRelationKind(String name) {
        return Optional.ofNullable(relationKinds.get(name));
    }

    public boolean hasElementKind(String name) {
        return elementKinds.containsKey(name);
    }

    public boolean hasRelationKind(String name) {
        return relationKinds.containsKey(name);
    }

    /**
     * Composes this vocabulary with another, merging overlapping kinds and preserving insertion order.
     */
    public Vocabulary merge(Vocabulary other) {
        Objects.requireNonNull(other, "other must not be null");
        Builder builder = builder(this.name);
        this.elementKinds.values().forEach(builder::elementKind);
        other.elementKinds.values().forEach(builder::elementKind);
        this.relationKinds.values().forEach(builder::relationKind);
        other.relationKinds.values().forEach(builder::relationKind);
        if (this.elementKinds.isEmpty() && this.relationKinds.isEmpty()
                && other.elementKinds.isEmpty() && other.relationKinds.isEmpty()) {
            builder.allowAdHocKinds(this.allowAdHocKinds || other.allowAdHocKinds);
        } else if (this.allowAdHocKinds && other.allowAdHocKinds) {
            builder.allowAdHocKinds(true);
        } else {
            builder.allowAdHocKinds(false);
        }
        return builder.build();
    }

    public static final class Builder {
        private final String name;
        private final Map<String, ElementKind> elementKinds = new LinkedHashMap<>();
        private final Map<String, RelationKind> relationKinds = new LinkedHashMap<>();
        private Boolean allowAdHocExplicit;

        private Builder(String name) {
            this.name = name;
        }

        public Builder elementKind(ElementKind kind) {
            Objects.requireNonNull(kind, "kind must not be null");
            elementKinds.merge(kind.name(), kind, ElementKind::merge);
            return this;
        }

        public Builder relationKind(RelationKind kind) {
            Objects.requireNonNull(kind, "kind must not be null");
            relationKinds.merge(kind.name(), kind, RelationKind::merge);
            return this;
        }

        public Builder allowAdHocKinds(boolean allow) {
            this.allowAdHocExplicit = allow;
            return this;
        }

        public Vocabulary build() {
            return new Vocabulary(this);
        }
    }
}
