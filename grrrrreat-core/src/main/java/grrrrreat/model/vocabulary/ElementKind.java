package grrrrreat.model.vocabulary;

import grrrrreat.model.Element;

import java.util.ArrayList;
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
public final class ElementKind {

    private final String name;
    private final Set<String> allowedChildren;
    private final Set<String> defaultTags;
    private final Map<String, Object> defaultProperties;
    private final List<Function<Element, List<String>>> validators;

    private ElementKind(Builder builder) {
        this.name = Objects.requireNonNull(builder.name, "name must not be null").trim();
        if (this.name.isEmpty()) {
            throw new IllegalArgumentException("ElementKind name must not be blank");
        }
        this.allowedChildren = Collections.unmodifiableSet(new LinkedHashSet<>(builder.allowedChildren));
        this.defaultTags = Collections.unmodifiableSet(new LinkedHashSet<>(builder.defaultTags));
        this.defaultProperties = Collections.unmodifiableMap(new LinkedHashMap<>(builder.defaultProperties));
        this.validators = List.copyOf(builder.validators);
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    public String name() {
        return name;
    }

    /**
     * Returns the permitted child element kind names, or an empty set if any child kind is allowed.
     */
    public Set<String> allowedChildren() {
        return allowedChildren;
    }

    public Set<String> defaultTags() {
        return defaultTags;
    }

    public Map<String, Object> defaultProperties() {
        return defaultProperties;
    }

    public List<Function<Element, List<String>>> validators() {
        return validators;
    }

    public boolean isChildAllowed(String childKind) {
        return allowedChildren.isEmpty() || allowedChildren.contains(childKind);
    }

    /**
     * Merges two definitions of the same element kind, combining allowed children, defaults, and validators.
     */
    public ElementKind merge(ElementKind other) {
        Objects.requireNonNull(other, "other must not be null");
        if (!this.name.equals(other.name)) {
            throw new IllegalArgumentException("Cannot merge ElementKinds with different names: " + name + " vs " + other.name);
        }
        Builder builder = builder(this.name);
        builder.allowedChildren.addAll(this.allowedChildren);
        builder.allowedChildren.addAll(other.allowedChildren);
        builder.defaultTags.addAll(this.defaultTags);
        builder.defaultTags.addAll(other.defaultTags);
        builder.defaultProperties.putAll(this.defaultProperties);
        builder.defaultProperties.putAll(other.defaultProperties);
        builder.validators.addAll(this.validators);
        builder.validators.addAll(other.validators);
        return builder.build();
    }

    public static final class Builder {
        private final String name;
        private final Set<String> allowedChildren = new LinkedHashSet<>();
        private final Set<String> defaultTags = new LinkedHashSet<>();
        private final Map<String, Object> defaultProperties = new LinkedHashMap<>();
        private final List<Function<Element, List<String>>> validators = new ArrayList<>();

        private Builder(String name) {
            this.name = name;
        }

        public Builder allowChildren(String... kinds) {
            for (String kind : kinds) {
                if (kind != null && !kind.isBlank()) {
                    allowedChildren.add(kind.trim());
                }
            }
            return this;
        }

        public Builder allowChildren(Iterable<String> kinds) {
            for (String kind : kinds) {
                if (kind != null && !kind.isBlank()) {
                    allowedChildren.add(kind.trim());
                }
            }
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

        public Builder validator(Function<Element, List<String>> validator) {
            if (validator != null) {
                validators.add(validator);
            }
            return this;
        }

        public ElementKind build() {
            return new ElementKind(this);
        }
    }
}
