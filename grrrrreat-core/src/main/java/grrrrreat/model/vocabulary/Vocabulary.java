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
public record Vocabulary(
        String name,
        Map<String, ElementKind> elementKinds,
        Map<String, RelationKind> relationKinds,
        boolean allowAdHocKinds
) {
    public Vocabulary {
        name = (name == null || name.isBlank()) ? "default" : name.trim();
        elementKinds = Collections.unmodifiableMap(new LinkedHashMap<>(elementKinds == null ? Map.of() : elementKinds));
        relationKinds = Collections.unmodifiableMap(new LinkedHashMap<>(relationKinds == null ? Map.of() : relationKinds));
    }

    public static Vocabulary empty() {
        return builder("ad-hoc").allowAdHocKinds(true).build();
    }

    public static Builder builder(String name) {
        return new Builder(name);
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
        Builder builder = builder(name);
        elementKinds.values().forEach(builder::elementKind);
        other.elementKinds.values().forEach(builder::elementKind);
        relationKinds.values().forEach(builder::relationKind);
        other.relationKinds.values().forEach(builder::relationKind);
        if (elementKinds.isEmpty() && relationKinds.isEmpty()
                && other.elementKinds.isEmpty() && other.relationKinds.isEmpty()) {
            builder.allowAdHocKinds(allowAdHocKinds || other.allowAdHocKinds);
        } else {
            builder.allowAdHocKinds(allowAdHocKinds && other.allowAdHocKinds);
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
            boolean effectiveAllowAdHoc = allowAdHocExplicit != null
                    ? allowAdHocExplicit
                    : elementKinds.isEmpty() && relationKinds.isEmpty();
            return new Vocabulary(name, elementKinds, relationKinds, effectiveAllowAdHoc);
        }
    }
}
