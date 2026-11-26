package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.MissingMethodException;
import grrrrreat.ext.ModelExtension;
import grrrrreat.model.Element;
import grrrrreat.model.ElementKind;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.RelationKind;
import grrrrreat.model.Relationship;
import grrrrreat.model.ValidationIssue;
import grrrrreat.model.Vocabulary;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Groovy DSL builder for {@code model("...") { ... }}.
 */
public final class ModelBuilder extends GroovyObjectSupport {

    private final String name;
    private String description = "";
    private final Map<String, Object> metadata = new LinkedHashMap<>();
    private boolean strictValidation = true;
    private Vocabulary vocabulary = Vocabulary.empty();
    private final ModelDsl.ExecutionContext ctx;

    final Map<String, ElementSpec> specsById = new LinkedHashMap<>();
    final List<ElementSpec> rootSpecs = new ArrayList<>();
    final List<PendingRelationship> pendingRelationships = new ArrayList<>();
    final Map<String, ElementRef> refCache = new LinkedHashMap<>();
    private int autoIdCounter = 0;

    public ModelBuilder(String name, ModelDsl.ExecutionContext ctx) {
        this.name = name;
        this.ctx = ctx;
        for (ModelExtension ext : ctx.extensions) {
            if (ext.vocabulary() != null) {
                this.vocabulary = this.vocabulary.merge(ext.vocabulary());
            }
        }
    }

    public Vocabulary getCurrentVocabulary() {
        return vocabulary;
    }

    public void description(String description) {
        this.description = description == null ? "" : description;
    }

    public void metadata(Map<String, Object> meta) {
        if (meta != null) {
            this.metadata.putAll(meta);
        }
    }

    public void strictValidation(boolean strict) {
        this.strictValidation = strict;
    }

    public void vocabulary(
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = VocabularyBuilder.class) Closure<?> body
    ) {
        vocabulary(this.name, body);
    }

    public void vocabulary(
            String vocabName,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = VocabularyBuilder.class) Closure<?> body
    ) {
        VocabularyBuilder vb = new VocabularyBuilder(vocabName, ctx);
        DslSupport.runDelegate(body, vb);
        Vocabulary built = vb.build();
        ctx.vocabularies.put(built.name(), built);
        this.vocabulary = this.vocabulary.merge(built);
    }

    public void use(Vocabulary other) {
        if (other != null) {
            this.vocabulary = this.vocabulary.merge(other);
        }
    }

    public void use(String vocabularyName) {
        Vocabulary found = ctx.vocabularies.get(vocabularyName);
        if (found == null) {
            throw new ModelDslException("Unknown vocabulary: '" + vocabularyName + "'");
        }
        use(found);
    }

    public void includeVocabulary(String path) {
        Object res = ctx.evalFile(path);
        if (res instanceof Vocabulary v) {
            use(v);
        } else if (ctx.lastVocabulary != null) {
            use(ctx.lastVocabulary);
        }
    }

    public Object include(String path) {
        return ctx.evalFile(path);
    }

    public ElementRef element(String id) {
        return refCache.computeIfAbsent(id, k -> new ElementRef(this, k));
    }

    public ElementRef element(String kind, Object firstArg, Object... restArgs) {
        Object[] combined = new Object[1 + (restArgs == null ? 0 : restArgs.length)];
        combined[0] = firstArg;
        if (restArgs != null && restArgs.length > 0) {
            System.arraycopy(restArgs, 0, combined, 1, restArgs.length);
        }
        return createElement(kind, null, combined);
    }

    public ElementRef declareElement(String kind, String id, String elName) {
        return createElement(kind, null, new Object[]{id, elName});
    }

    public ElementRef declareElement(String kind, String id, String elName, Closure<?> body) {
        return createElement(kind, null, new Object[]{id, elName, body});
    }

    public RelationshipBuilder relate(Object source, Object target) {
        return relate(source, target, "relatesTo", "", null);
    }

    public RelationshipBuilder relate(Object source, Object target, String kind) {
        return relate(source, target, kind, "", null);
    }

    public RelationshipBuilder relate(Object source, Object target, String kind, String label) {
        return relate(source, target, kind, label, null);
    }

    public RelationshipBuilder relate(
            Object source,
            Object target,
            String kind,
            String label,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = RelationshipBuilder.class) Closure<?> body
    ) {
        String srcId = extractTargetId(source);
        String tgtId = extractTargetId(target);
        String relKind = kind == null ? "relatesTo" : kind;
        PendingRelationship pending = new PendingRelationship(srcId, tgtId, relKind, label, vocabulary);
        RelationshipBuilder rb = new RelationshipBuilder(pending);
        if (body != null) {
            DslSupport.runDelegate(body, rb);
        }
        pendingRelationships.add(pending);
        return rb;
    }

    public RelationshipBuilder relate(Map<String, Object> args) {
        return relate(args, null);
    }

    @SuppressWarnings("unchecked")
    public RelationshipBuilder relate(
            Map<String, Object> args,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = RelationshipBuilder.class) Closure<?> body
    ) {
        Object src = args.containsKey("from") ? args.get("from") : args.get("source");
        Object tgt = args.containsKey("to") ? args.get("to") : args.get("target");
        if (src == null || tgt == null) {
            throw new ModelDslException("relate(Map) requires 'from' and 'to' arguments");
        }
        String kind = args.get("kind") != null ? args.get("kind").toString() : "relatesTo";
        String label = args.get("label") != null ? args.get("label").toString() : "";
        RelationshipBuilder rb = relate(src, tgt, kind, label, null);
        if (args.containsKey("directed") && args.get("directed") != null) {
            rb.directed(DslSupport.toBoolean(args.get("directed")));
        }
        if (args.get("tags") instanceof Collection<?> col) {
            rb.tags(col.stream().map(String::valueOf).toArray(String[]::new));
        }
        if (args.get("props") instanceof Map<?, ?> map) {
            rb.props((Map<String, Object>) map);
        }
        if (body != null) {
            DslSupport.runDelegate(body, rb);
        }
        return rb;
    }

    boolean canHandleMethod(String methodName) {
        return vocabulary.hasElementKind(methodName) || ctx.macros.containsKey(methodName);
    }

    Object invokeDslMethod(String methodName, Object[] argArr) {
        if (vocabulary.hasElementKind(methodName)) {
            return createElement(methodName, null, argArr);
        }
        if (ctx.macros.containsKey(methodName)) {
            return ctx.macros.get(methodName).apply(this, argArr);
        }
        throw new MissingMethodException(methodName, this.getClass(), argArr);
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        if (canHandleMethod(name)) {
            return invokeDslMethod(name, argArr);
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }

    @SuppressWarnings("unchecked")
    ElementRef createElement(String kind, ElementSpec parent, Object[] rawArgs) {
        List<Object> args = new ArrayList<>();
        if (rawArgs != null) {
            for (Object a : rawArgs) {
                args.add(a);
            }
        }
        Closure<?> body = null;
        if (!args.isEmpty() && args.getLast() instanceof Closure<?> c) {
            body = c;
            args.removeLast();
        }

        String id = null;
        String elName = null;
        String desc = "";
        Set<String> extraTags = new LinkedHashSet<>();
        Map<String, Object> extraProps = new LinkedHashMap<>();

        if (args.size() == 1 && args.getFirst() instanceof Map<?, ?> m) {
            id = m.get("id") != null ? m.get("id").toString() : null;
            elName = m.get("name") != null ? m.get("name").toString() : id;
            desc = m.get("description") != null ? m.get("description").toString() : "";
            if (m.get("tags") instanceof Collection<?> col) {
                col.forEach(t -> extraTags.add(String.valueOf(t)));
            }
            if (m.get("props") instanceof Map<?, ?> pMap) {
                pMap.forEach((k, v) -> extraProps.put(String.valueOf(k), v));
            }
        } else if (args.size() == 1) {
            elName = args.getFirst() != null ? args.getFirst().toString() : null;
            id = slugify(elName);
        } else if (args.size() == 2) {
            id = args.get(0) != null ? args.get(0).toString() : null;
            elName = args.get(1) != null ? args.get(1).toString() : null;
        } else if (args.size() >= 3) {
            id = args.get(0) != null ? args.get(0).toString() : null;
            elName = args.get(1) != null ? args.get(1).toString() : null;
            desc = args.get(2) != null ? args.get(2).toString() : "";
        } else {
            throw new ModelDslException("Element '" + kind + "' requires at least a name or map of properties");
        }

        if (elName == null || elName.isBlank()) {
            throw new ModelDslException("Element of kind '" + kind + "' must have a non-blank name");
        }
        if (id == null || id.isBlank()) {
            id = slugify(elName);
        }
        if (specsById.containsKey(id)) {
            throw new ModelDslException("Duplicate element id '" + id + "' in model '" + name + "'");
        }

        ElementSpec spec = new ElementSpec(id, kind, elName, desc, parent);
        vocabulary.findElementKind(kind).ifPresent(ek -> {
            spec.tags.addAll(ek.defaultTags());
            spec.props.putAll(ek.defaultProps());
        });
        spec.tags.addAll(extraTags);
        spec.props.putAll(extraProps);

        specsById.put(id, spec);
        if (parent == null) {
            rootSpecs.add(spec);
        } else {
            parent.children.add(spec);
        }

        if (body != null) {
            ElementBuilder eb = new ElementBuilder(this, spec);
            DslSupport.runDelegate(body, eb);
        }

        return element(id);
    }

    String extractTargetId(Object target) {
        if (target instanceof ElementRef ref) {
            return ref.getId();
        }
        if (target instanceof Element el) {
            return el.id();
        }
        if (target instanceof CharSequence cs) {
            return cs.toString();
        }
        throw new ModelDslException("Invalid relationship endpoint: " + target);
    }

    private String slugify(String text) {
        String slug = (text == null ? "" : text).toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "el-" + (++autoIdCounter);
        }
        return slug;
    }

    public Model build() {
        Map<String, Element> builtById = new LinkedHashMap<>();
        List<Element> roots = new ArrayList<>(rootSpecs.size());
        for (ElementSpec rs : rootSpecs) {
            roots.add(buildElement(rs, null, builtById));
        }

        List<Relationship> rels = new ArrayList<>(pendingRelationships.size());
        int relIdx = 1;
        for (PendingRelationship pr : pendingRelationships) {
            Element src = builtById.get(pr.sourceId);
            if (src == null) {
                throw new ModelDslException("Relationship from unknown source element '" + pr.sourceId + "'");
            }
            Element tgt = builtById.get(pr.targetId);
            if (tgt == null) {
                throw new ModelDslException("Relationship from '" + pr.sourceId + "' references unknown target element '" + pr.targetId + "'");
            }
            rels.add(new Relationship(
                    "rel-" + (relIdx++),
                    src,
                    tgt,
                    pr.kind,
                    pr.label,
                    pr.directed,
                    pr.tags,
                    pr.props
            ));
        }

        List<Function<Model, List<ValidationIssue>>> extValidators = new ArrayList<>();
        for (ModelExtension ext : ctx.extensions) {
            if (ext.validators() != null) {
                extValidators.addAll(ext.validators());
            }
        }

        Model model = new Model(name, description, vocabulary, roots, builtById, rels, metadata, extValidators);
        for (ModelExtension ext : ctx.extensions) {
            Consumer<Model> pp = ext.postProcessor();
            if (pp != null) {
                pp.accept(model);
            }
        }

        if (strictValidation) {
            List<ValidationIssue> errors = model.validate().stream()
                    .filter(i -> i.severity() == ValidationIssue.Severity.ERROR)
                    .toList();
            if (!errors.isEmpty()) {
                String summary = String.join("\n",
                        errors.stream().map(i -> "- [" + i.code() + "] " + i.message()).toList());
                throw new ModelDslException("Model validation failed for '" + name + "':\n" + summary);
            }
        }
        return model;
    }

    private Element buildElement(ElementSpec spec, Element parent, Map<String, Element> builtById) {
        Element el = new Element(spec.id, spec.kind, spec.name, spec.description, parent, spec.tags, spec.props);
        builtById.put(el.id(), el);
        for (ElementSpec child : spec.children) {
            buildElement(child, el, builtById);
        }
        return el;
    }

    Map<String, BiFunction<Object, Object[], Object>> getMacros() {
        return ctx.macros;
    }

    static final class ElementSpec {
        final String id;
        final String kind;
        String name;
        String description;
        final ElementSpec parent;
        final List<ElementSpec> children = new ArrayList<>();
        final Set<String> tags = new LinkedHashSet<>();
        final Map<String, Object> props = new LinkedHashMap<>();

        ElementSpec(String id, String kind, String name, String description, ElementSpec parent) {
            this.id = id;
            this.kind = kind;
            this.name = name;
            this.description = description;
            this.parent = parent;
        }
    }

    static final class PendingRelationship {
        final String sourceId;
        final String targetId;
        final String kind;
        String label;
        boolean directed;
        final Set<String> tags = new LinkedHashSet<>();
        final Map<String, Object> props = new LinkedHashMap<>();

        PendingRelationship(String sourceId, String targetId, String kind, String label, Vocabulary vocabulary) {
            this.sourceId = sourceId;
            this.targetId = targetId;
            this.kind = kind;
            this.label = label == null ? "" : label;
            RelationKind rk = vocabulary.findRelationKind(kind).orElse(null);
            if (rk != null) {
                this.directed = rk.directed();
                this.tags.addAll(rk.defaultTags());
                this.props.putAll(rk.defaultProps());
            } else {
                this.directed = true;
            }
        }
    }
}
