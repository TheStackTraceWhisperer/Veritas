package grrrrreat.model.vocabulary;

import grrrrreat.model.Element;
import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Defines a user-declared kind of element within a {@link Vocabulary}, including nesting rules,
 * default tags/properties, and custom validation callbacks.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record ElementKind(
        String name,
        @Singular("allowedChild") Set<String> allowedChildren,
        @Singular Set<String> defaultTags,
        @Singular("defaultProperty") Map<String, Object> defaultProperties,
        @Singular List<Function<Element, List<String>>> validators
) {
    public ElementKind {
        name = Objects.requireNonNull(name, "name must not be null").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("ElementKind name must not be blank");
        }
        allowedChildren = normalizeNames(allowedChildren);
        defaultTags = normalizeNames(defaultTags);
        defaultProperties = Collections.unmodifiableMap(
                new LinkedHashMap<>(defaultProperties == null ? Map.of() : defaultProperties));
        validators = List.copyOf(validators == null ? List.of() : validators);
    }

    public static Builder builder(String name) {
        return new Builder().name(name);
    }

    public boolean isChildAllowed(String childKind) {
        return allowedChildren.isEmpty() || allowedChildren.contains(childKind);
    }

    /**
     * Merges two definitions of the same element kind, combining allowed children, defaults, and validators.
     */
    public ElementKind merge(ElementKind other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!name.equals(other.name)) {
            throw new IllegalArgumentException(
                    "Cannot merge ElementKinds with different names: " + name + " vs " + other.name);
        }
        return builder(name)
                .allowedChildren(allowedChildren)
                .allowedChildren(other.allowedChildren)
                .defaultTags(defaultTags)
                .defaultTags(other.defaultTags)
                .defaultProperties(defaultProperties)
                .defaultProperties(other.defaultProperties)
                .validators(validators)
                .validators(other.validators)
                .build();
    }

    private static Set<String> normalizeNames(Set<String> items) {
        if (items == null || items.isEmpty()) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String item : items) {
            if (item != null && !item.isBlank()) {
                normalized.add(item.trim());
            }
        }
        return Collections.unmodifiableSet(normalized);
    }
}
