package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import grrrrreat.model.ElementKind;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.RelationKind;
import grrrrreat.model.Vocabulary;

import java.util.Collection;
import java.util.Map;

/**
 * Groovy DSL builder for declaring {@link ElementKind}s, {@link RelationKind}s, and vocabulary composition.
 */
public final class VocabularyBuilder {

    private final Vocabulary.Builder builder;
    private final ModelDsl.ExecutionContext ctx;

    public VocabularyBuilder(String name, ModelDsl.ExecutionContext ctx) {
        this.builder = Vocabulary.builder(name);
        this.ctx = ctx;
    }

    public void allowAdHocKinds(boolean allow) {
        builder.allowAdHocKinds(allow);
    }

    public void use(Vocabulary other) {
        if (other != null) {
            other.elementKinds().values().forEach(builder::elementKind);
            other.relationKinds().values().forEach(builder::relationKind);
        }
    }

    public void use(String vocabularyName) {
        Vocabulary found = ctx.vocabularies.get(vocabularyName);
        if (found == null) {
            throw new ModelDslException("Unknown vocabulary: '" + vocabularyName + "'");
        }
        use(found);
    }

    public void elementKind(String name) {
        elementKind(name, (Closure<?>) null);
    }

    public void elementKind(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ElementKindBuilder.class) Closure<?> body
    ) {
        ElementKindBuilder kb = new ElementKindBuilder(name);
        if (body != null) {
            DslSupport.runDelegate(body, kb);
        }
        builder.elementKind(kb.build());
    }

    public void elementKind(Map<String, Object> args, String name) {
        ElementKindBuilder kb = new ElementKindBuilder(name);
        applyElementKindMap(kb, args);
        builder.elementKind(kb.build());
    }

    public void elementKind(String name, Map<String, Object> args) {
        elementKind(args, name);
    }

    public void relationKind(String name) {
        relationKind(name, (Closure<?>) null);
    }

    public void relationKind(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = RelationKindBuilder.class) Closure<?> body
    ) {
        RelationKindBuilder kb = new RelationKindBuilder(name);
        if (body != null) {
            DslSupport.runDelegate(body, kb);
        }
        builder.relationKind(kb.build());
    }

    public void relationKind(Map<String, Object> args, String name) {
        RelationKindBuilder kb = new RelationKindBuilder(name);
        applyRelationKindMap(kb, args);
        builder.relationKind(kb.build());
    }

    public void relationKind(String name, Map<String, Object> args) {
        relationKind(args, name);
    }

    @SuppressWarnings("unchecked")
    private static void applyElementKindMap(ElementKindBuilder kb, Map<String, Object> args) {
        if (args == null) {
            return;
        }
        Object allows = args.get("allows");
        if (allows instanceof Collection<?> col) {
            kb.allows(col.stream().map(String::valueOf).toArray(String[]::new));
        } else if (allows != null) {
            kb.allows(allows.toString());
        }
        Object tags = args.get("tags");
        if (tags instanceof Collection<?> col) {
            kb.tags(col.stream().map(String::valueOf).toArray(String[]::new));
        } else if (tags != null) {
            kb.tags(tags.toString());
        }
        Object props = args.get("props");
        if (props instanceof Map<?, ?> map) {
            kb.props((Map<String, Object>) map);
        }
    }

    @SuppressWarnings("unchecked")
    private static void applyRelationKindMap(RelationKindBuilder kb, Map<String, Object> args) {
        if (args == null) {
            return;
        }
        if (args.containsKey("directed")) {
            kb.directed(DslSupport.toBoolean(args.get("directed")));
        }
        Object tags = args.get("tags");
        if (tags instanceof Collection<?> col) {
            kb.tags(col.stream().map(String::valueOf).toArray(String[]::new));
        }
        Object props = args.get("props");
        if (props instanceof Map<?, ?> map) {
            kb.props((Map<String, Object>) map);
        }
    }

    public Vocabulary build() {
        return builder.build();
    }
}
