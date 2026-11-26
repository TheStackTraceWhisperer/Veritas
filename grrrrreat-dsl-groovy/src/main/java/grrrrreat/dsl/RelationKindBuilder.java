package grrrrreat.dsl;

import grrrrreat.model.RelationKind;

import java.util.Map;

/**
 * Groovy DSL builder for configuring a {@link RelationKind}.
 */
public final class RelationKindBuilder {

    private final RelationKind.Builder builder;

    public RelationKindBuilder(String name) {
        this.builder = RelationKind.builder(name);
    }

    public void directed(boolean directed) {
        builder.directed(directed);
    }

    public void tags(String... tags) {
        builder.defaultTags(tags);
    }

    public void props(Map<String, Object> props) {
        builder.defaultProps(props);
    }

    public void prop(String key, Object value) {
        builder.defaultProp(key, value);
    }

    public RelationKind build() {
        return builder.build();
    }
}
