package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.MissingMethodException;

import java.util.Map;

/**
 * Groovy DSL builder for configuring an element and declaring nested child elements.
 */
public final class ElementBuilder extends GroovyObjectSupport {

    private final ModelBuilder modelBuilder;
    private final ModelBuilder.ElementSpec spec;

    ElementBuilder(ModelBuilder modelBuilder, ModelBuilder.ElementSpec spec) {
        this.modelBuilder = modelBuilder;
        this.spec = spec;
    }

    public String getId() {
        return spec.id;
    }

    public void description(String description) {
        spec.description = description == null ? "" : description;
    }

    public void tags(String... tags) {
        if (tags == null) {
            return;
        }
        for (String tag : tags) {
            if (tag != null && !tag.isBlank()) {
                spec.tags.add(tag.trim());
            }
        }
    }

    public void tag(String tag) {
        if (tag != null && !tag.isBlank()) {
            spec.tags.add(tag.trim());
        }
    }

    public void props(Map<String, Object> props) {
        if (props != null) {
            spec.props.putAll(props);
        }
    }

    public void prop(String key, Object value) {
        if (key != null) {
            spec.props.put(key, value);
        }
    }

    public ElementRef element(String id) {
        return modelBuilder.element(id);
    }

    public ElementRef element(String kind, Object firstArg, Object... restArgs) {
        Object[] combined = new Object[1 + (restArgs == null ? 0 : restArgs.length)];
        combined[0] = firstArg;
        if (restArgs != null && restArgs.length > 0) {
            System.arraycopy(restArgs, 0, combined, 1, restArgs.length);
        }
        return modelBuilder.createElement(kind, spec, combined);
    }

    public ElementRef declareElement(String kind, String id, String elName) {
        return modelBuilder.createElement(kind, spec, new Object[]{id, elName});
    }

    public ElementRef declareElement(String kind, String id, String elName, Closure<?> body) {
        return modelBuilder.createElement(kind, spec, new Object[]{id, elName, body});
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        if (modelBuilder.getCurrentVocabulary().hasElementKind(name)) {
            return modelBuilder.createElement(name, spec, argArr);
        }
        if (modelBuilder.getMacros().containsKey(name)) {
            return modelBuilder.getMacros().get(name).apply(this, argArr);
        }
        if ("relatesTo".equals(name) || modelBuilder.getCurrentVocabulary().hasRelationKind(name)) {
            return new ElementRef(modelBuilder, spec.id).invokeMethod(name, argArr);
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }
}
