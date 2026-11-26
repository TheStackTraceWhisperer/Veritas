package grrrrreat.model;

import grrrrreat.model.validation.SourceSpan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A node in a hierarchical architecture or domain model graph.
 */
public final class Element {

    private final String id;
    private final String kind;
    private final String name;
    private final String description;
    private final Element parent;
    private final List<Element> children = new ArrayList<>();
    private final Set<String> tags;
    private final Map<String, Object> properties;
    private final SourceSpan sourceSpan;

    public Element(
            String id,
            String kind,
            String name,
            String description,
            Element parent,
            Set<String> tags,
            Map<String, Object> properties
    ) {
        this(id, kind, name, description, parent, tags, properties, null);
    }

    public Element(
            String id,
            String kind,
            String name,
            String description,
            Element parent,
            Set<String> tags,
            Map<String, Object> properties,
            SourceSpan sourceSpan
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null").trim();
        this.kind = Objects.requireNonNull(kind, "kind must not be null").trim();
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.description = description == null ? "" : description;
        this.parent = parent;
        this.tags = Collections.unmodifiableSet(new LinkedHashSet<>(tags == null ? Set.of() : tags));
        this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties == null ? Map.of() : properties));
        this.sourceSpan = sourceSpan;
        if (parent != null) {
            parent.children.add(this);
        }
    }

    public SourceSpan sourceSpan() {
        return sourceSpan;
    }

    public String id() {
        return id;
    }

    public String kind() {
        return kind;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Element parent() {
        return parent;
    }

    public List<Element> children() {
        return Collections.unmodifiableList(children);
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

    /**
     * Returns the hierarchical path from root to this element joined by '/'.
     */
    public String qualifiedId() {
        if (parent == null) {
            return id;
        }
        List<String> parts = new ArrayList<>();
        Element current = this;
        while (current != null) {
            parts.add(current.id);
            current = current.parent;
        }
        Collections.reverse(parts);
        return String.join("/", parts);
    }

    /**
     * Returns ancestors ordered from direct parent up to the root element.
     */
    public List<Element> ancestors() {
        List<Element> result = new ArrayList<>();
        Element current = parent;
        while (current != null) {
            result.add(current);
            current = current.parent;
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Returns all descendants in depth-first pre-order.
     */
    public List<Element> descendants() {
        List<Element> result = new ArrayList<>();
        collectDescendants(this, result);
        return Collections.unmodifiableList(result);
    }

    private static void collectDescendants(Element node, List<Element> collected) {
        for (Element child : node.children) {
            collected.add(child);
            collectDescendants(child, collected);
        }
    }

    public boolean isAncestorOf(Element other) {
        if (other == null) {
            return false;
        }
        Element current = other.parent;
        while (current != null) {
            if (current == this || current.id.equals(this.id)) {
                return true;
            }
            current = current.parent;
        }
        return false;
    }

    public int depth() {
        int depth = 0;
        Element current = parent;
        while (current != null) {
            depth++;
            current = current.parent;
        }
        return depth;
    }

    @Override
    public String toString() {
        return kind + "(" + id + ": " + name + ")";
    }
}
