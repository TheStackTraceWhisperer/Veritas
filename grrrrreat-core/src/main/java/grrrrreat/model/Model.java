package grrrrreat.model;

import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.ElementKind;
import grrrrreat.model.vocabulary.Vocabulary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Immutable hierarchical graph model holding {@link Element}s, {@link Relationship}s,
 * its {@link Vocabulary}, and arbitrary metadata.
 */
public final class Model {

    private final String name;
    private final String description;
    private final Vocabulary vocabulary;
    private final List<Element> roots;
    private final Map<String, Element> elementsById;
    private final List<Relationship> relationships;
    private final Map<String, Object> metadata;
    private final List<Function<Model, List<ValidationIssue>>> extraValidators;

    public Model(
            String name,
            String description,
            Vocabulary vocabulary,
            List<Element> roots,
            Map<String, Element> elementsById,
            List<Relationship> relationships,
            Map<String, Object> metadata
    ) {
        this(name, description, vocabulary, roots, elementsById, relationships, metadata, List.of());
    }

    public Model(
            String name,
            String description,
            Vocabulary vocabulary,
            List<Element> roots,
            Map<String, Element> elementsById,
            List<Relationship> relationships,
            Map<String, Object> metadata,
            List<Function<Model, List<ValidationIssue>>> extraValidators
    ) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.description = description == null ? "" : description;
        this.vocabulary = vocabulary == null ? Vocabulary.empty() : vocabulary;
        this.roots = List.copyOf(roots == null ? List.of() : roots);
        this.elementsById = Collections.unmodifiableMap(new LinkedHashMap<>(elementsById == null ? Map.of() : elementsById));
        this.relationships = List.copyOf(relationships == null ? List.of() : relationships);
        this.metadata = Collections.unmodifiableMap(new LinkedHashMap<>(metadata == null ? Map.of() : metadata));
        this.extraValidators = List.copyOf(extraValidators == null ? List.of() : extraValidators);
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Vocabulary vocabulary() {
        return vocabulary;
    }

    public List<Element> roots() {
        return roots;
    }

    public Map<String, Element> elementsById() {
        return elementsById;
    }

    public List<Relationship> relationships() {
        return relationships;
    }

    public Map<String, Object> metadata() {
        return metadata;
    }

    public Element element(String id) {
        Element found = elementsById.get(id);
        if (found == null) {
            throw new NoSuchElementException("Unknown element id: '" + id + "' in model '" + name + "'");
        }
        return found;
    }

    public Optional<Element> findElement(String id) {
        return Optional.ofNullable(elementsById.get(id));
    }

    /**
     * Returns all elements in deterministic depth-first pre-order.
     */
    public List<Element> elements() {
        List<Element> ordered = new ArrayList<>(elementsById.size());
        for (Element root : roots) {
            ordered.add(root);
            ordered.addAll(root.descendants());
        }
        return Collections.unmodifiableList(ordered);
    }

    public List<Element> elementsOfKind(String kind) {
        return elements().stream().filter(element -> element.kind().equals(kind)).toList();
    }

    public List<Element> elementsWithTag(String tag) {
        return elements().stream().filter(element -> element.hasTag(tag)).toList();
    }

    public List<Element> findElements(Predicate<Element> predicate) {
        Objects.requireNonNull(predicate, "predicate must not be null");
        return elements().stream().filter(predicate).toList();
    }

    public List<Relationship> relationshipsFrom(Element element) {
        Objects.requireNonNull(element, "element must not be null");
        return relationships.stream().filter(relationship -> relationship.source().id().equals(element.id())).toList();
    }

    public List<Relationship> relationshipsTo(Element element) {
        Objects.requireNonNull(element, "element must not be null");
        return relationships.stream().filter(relationship -> relationship.target().id().equals(element.id())).toList();
    }

    public List<Relationship> relationshipsTouching(Element element) {
        Objects.requireNonNull(element, "element must not be null");
        String id = element.id();
        return relationships.stream()
                .filter(relationship -> relationship.source().id().equals(id) || relationship.target().id().equals(id))
                .toList();
    }

    public List<Relationship> relationshipsBetween(Set<String> elementIds) {
        Objects.requireNonNull(elementIds, "elementIds must not be null");
        return relationships.stream()
                .filter(relationship -> elementIds.contains(relationship.source().id())
                        && elementIds.contains(relationship.target().id()))
                .toList();
    }

    /**
     * Validates elements, parent-child nesting rules, relationship kinds, and custom validators.
     */
    public List<ValidationIssue> validate() {
        List<ValidationIssue> issues = new ArrayList<>();
        validateElements(issues);
        validateRelationships(issues);
        runExtraValidators(issues);
        return Collections.unmodifiableList(issues);
    }

    private void validateElements(List<ValidationIssue> issues) {
        for (Element element : elements()) {
            Optional<ElementKind> elementKindOptional = vocabulary.findElementKind(element.kind());
            validateElementKind(element, elementKindOptional, issues);
            validateElementNesting(element, issues);
            runElementValidators(element, elementKindOptional, issues);
        }
    }

    private void validateElementKind(
            Element element,
            Optional<ElementKind> elementKindOptional,
            List<ValidationIssue> issues
    ) {
        if (elementKindOptional.isEmpty() && !vocabulary.allowAdHocKinds()) {
            issues.add(ValidationIssue.error(
                    "UNKNOWN_ELEMENT_KIND",
                    "Unknown element kind '" + element.kind() + "' for element '" + element.id() + "'",
                    element.id(),
                    element.sourceSpan()
            ));
        }
    }

    private void validateElementNesting(Element element, List<ValidationIssue> issues) {
        if (element.parent() == null) {
            return;
        }
        Optional<ElementKind> parentKindOptional = vocabulary.findElementKind(element.parent().kind());
        if (parentKindOptional.isEmpty()) {
            return;
        }
        ElementKind parentKind = parentKindOptional.get();
        if (!parentKind.isChildAllowed(element.kind())) {
            issues.add(ValidationIssue.error(
                    "INVALID_NESTING",
                    "Element '" + element.id() + "' of kind '" + element.kind()
                            + "' is not allowed inside '" + element.parent().id()
                            + "' of kind '" + parentKind.name() + "' (allowed: " + parentKind.allowedChildren() + ")",
                    element.id(),
                    element.sourceSpan()
            ));
        }
    }

    private static void runElementValidators(
            Element element,
            Optional<ElementKind> elementKindOptional,
            List<ValidationIssue> issues
    ) {
        if (elementKindOptional.isEmpty()) {
            return;
        }
        for (Function<Element, List<String>> validator : elementKindOptional.get().validators()) {
            addValidatorMessages(element, validator.apply(element), issues);
        }
    }

    private static void addValidatorMessages(
            Element element,
            List<String> messages,
            List<ValidationIssue> issues
    ) {
        if (messages == null) {
            return;
        }
        for (String message : messages) {
            if (message != null && !message.isBlank()) {
                issues.add(ValidationIssue.error("ELEMENT_VALIDATOR", message, element.id(), element.sourceSpan()));
            }
        }
    }

    private void validateRelationships(List<ValidationIssue> issues) {
        for (Relationship relationship : relationships) {
            if (!"relatesTo".equals(relationship.kind())
                    && !vocabulary.hasRelationKind(relationship.kind())
                    && !vocabulary.allowAdHocKinds()) {
                issues.add(ValidationIssue.error(
                        "UNKNOWN_RELATION_KIND",
                        "Unknown relation kind '" + relationship.kind() + "' on relationship '" + relationship.id() + "'",
                        relationship.id(),
                        relationship.sourceSpan()
                ));
            }
        }
    }

    private void runExtraValidators(List<ValidationIssue> issues) {
        for (Function<Model, List<ValidationIssue>> validator : extraValidators) {
            List<ValidationIssue> found = validator.apply(this);
            if (found != null) {
                issues.addAll(found);
            }
        }
    }
}
