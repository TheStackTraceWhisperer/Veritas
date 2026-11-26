package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.MissingMethodException;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Vocabulary;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Handle to a declared (or forward-referenced) model element supporting relationship verbs and {@code >>}.
 */
public final class ElementRef extends GroovyObjectSupport {

    private final ModelBuilder modelBuilder;
    private final String id;

    ElementRef(ModelBuilder modelBuilder, String id) {
        this.modelBuilder = modelBuilder;
        this.id = id;
    }

    public String getId() {
        return id;
    }

    @SuppressWarnings("unchecked")
    public RelationshipBuilder rightShift(Object target) {
        if (target instanceof Map<?, ?> m) {
            Object to = m.containsKey("to") ? m.get("to") : m.get("target");
            if (to == null) {
                throw new ModelDslException("Map passed to '>>' requires 'to'");
            }
            String kind = m.get("kind") != null ? m.get("kind").toString() : "relatesTo";
            String label = m.get("label") != null ? m.get("label").toString() : "";
            RelationshipBuilder rb = modelBuilder.relate(this, to, kind, label, null);
            if (m.containsKey("directed") && m.get("directed") != null) {
                rb.directed(DslSupport.toBoolean(m.get("directed")));
            }
            if (m.get("tags") instanceof Collection<?> col) {
                rb.tags(col.stream().map(String::valueOf).toArray(String[]::new));
            }
            if (m.get("props") instanceof Map<?, ?> pMap) {
                rb.props((Map<String, Object>) pMap);
            }
            return rb;
        }
        return modelBuilder.relate(this, target, "relatesTo", "", null);
    }

    public RelationshipBuilder relatesTo(Object target) {
        return relatesTo(target, "", null);
    }

    public RelationshipBuilder relatesTo(Object target, String label) {
        return relatesTo(target, label, null);
    }

    public RelationshipBuilder relatesTo(
            Object target,
            String label,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = RelationshipBuilder.class) Closure<?> body
    ) {
        return modelBuilder.relate(this, target, "relatesTo", label, body);
    }

    @SuppressWarnings("unchecked")
    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        Vocabulary vocab = modelBuilder.getCurrentVocabulary();
        if (!vocab.hasRelationKind(name) && !vocab.allowAdHocKinds()) {
            throw new ModelDslException("Unknown relation kind '" + name + "' on element '" + id
                    + "' (vocabulary '" + vocab.name() + "' does not declare it)");
        }
        List<Object> list = new ArrayList<>();
        for (Object a : argArr) {
            list.add(a);
        }
        Closure<?> body = null;
        if (!list.isEmpty() && list.getLast() instanceof Closure<?> c) {
            body = c;
            list.removeLast();
        }
        if (list.isEmpty()) {
            throw new MissingMethodException(name, this.getClass(), argArr);
        }
        Object target = list.getFirst();
        String label = list.size() >= 2 && list.get(1) != null ? list.get(1).toString() : "";
        if (target instanceof Map<?, ?> m && list.size() == 1) {
            Object to = m.containsKey("to") ? m.get("to") : m.get("target");
            if (to == null) {
                throw new ModelDslException("Relation '" + name + "' map requires 'to'");
            }
            label = m.get("label") != null ? m.get("label").toString() : "";
            RelationshipBuilder rb = modelBuilder.relate(this, to, name, label, null);
            if (m.containsKey("directed") && m.get("directed") != null) {
                rb.directed(DslSupport.toBoolean(m.get("directed")));
            }
            if (m.get("tags") instanceof Collection<?> col) {
                rb.tags(col.stream().map(String::valueOf).toArray(String[]::new));
            }
            if (m.get("props") instanceof Map<?, ?> pMap) {
                rb.props((Map<String, Object>) pMap);
            }
            if (body != null) {
                DslSupport.runDelegate(body, rb);
            }
            return rb;
        }
        return modelBuilder.relate(this, target, name, label, body);
    }

    @Override
    public String toString() {
        return "ElementRef(" + id + ")";
    }
}
