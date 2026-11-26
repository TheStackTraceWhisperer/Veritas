package grrrrreat.antlr.compiler;

import grrrrreat.model.validation.SourceSpan;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mutable intermediate representation of a parsed element before final {@link grrrrreat.model.Element} construction.
 */
final class ElementSpecification {
    final String id;
    final String kind;
    final String name;
    String description = "";
    final ElementSpecification parent;
    final SourceSpan span;
    final List<ElementSpecification> children = new ArrayList<>();
    final Set<String> tags = new LinkedHashSet<>();
    final Map<String, Object> properties = new LinkedHashMap<>();

    ElementSpecification(String id, String kind, String name, ElementSpecification parent, SourceSpan span) {
        this.id = id;
        this.kind = kind;
        this.name = name;
        this.parent = parent;
        this.span = span;
    }
}
