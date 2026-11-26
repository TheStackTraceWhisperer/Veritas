package grrrrreat.dsl;

import groovy.lang.Closure;
import grrrrreat.model.ElementKind;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Groovy DSL builder for configuring an {@link ElementKind}.
 */
public final class ElementKindBuilder {

    private final ElementKind.Builder builder;

    public ElementKindBuilder(String name) {
        this.builder = ElementKind.builder(name);
    }

    public void allows(String... kinds) {
        builder.allowChildren(kinds);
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

    public void validate(Closure<?> validator) {
        if (validator == null) {
            return;
        }
        builder.validator(el -> {
            Object res = validator.call(el);
            if (res == null) {
                return List.of();
            }
            if (res instanceof Collection<?> col) {
                List<String> out = new ArrayList<>();
                for (Object item : col) {
                    if (item != null) {
                        String s = item.toString();
                        if (!s.isBlank()) {
                            out.add(s);
                        }
                    }
                }
                return out;
            }
            String s = res.toString();
            return s.isBlank() ? List.of() : List.of(s);
        });
    }

    public ElementKind build() {
        return builder.build();
    }
}
