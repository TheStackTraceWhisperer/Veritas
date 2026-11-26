package grrrrreat.dsl;

import java.util.Map;

/**
 * Groovy DSL builder for configuring properties and tags on a relationship.
 */
public final class RelationshipBuilder {

    private final ModelBuilder.PendingRelationship pending;

    RelationshipBuilder(ModelBuilder.PendingRelationship pending) {
        this.pending = pending;
    }

    public void label(String label) {
        pending.label = label == null ? "" : label;
    }

    public void directed(boolean directed) {
        pending.directed = directed;
    }

    public void tags(String... tags) {
        if (tags == null) {
            return;
        }
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                pending.tags.add(tag.trim());
            }
        }
    }

    public void props(Map<String, Object> props) {
        if (props != null) {
            pending.props.putAll(props);
        }
    }

    public void prop(String key, Object value) {
        if (key != null) {
            pending.props.put(key, value);
        }
    }
}
