package grrrrreat.antlr.compiler;

import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.model.validation.SourceSpan;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Compiles {@code selectorExpression} clauses for view selection, edge filtering, and style rules,
 * recording symbol references and semantic diagnostics.
 */
final class SelectorCompiler {

    private SelectorCompiler() {
    }

    static int specificity(List<GrrrrreatParser.SelectorExpressionContext> selectors) {
        int specificity = 0;
        for (GrrrrreatParser.SelectorExpressionContext selector : selectors) {
            specificity += selectorTermSpecificity(selector.key.getText());
        }
        return specificity;
    }

    private static int selectorTermSpecificity(String key) {
        if ("kind".equals(key)) {
            return 10;
        }
        if ("tag".equals(key)) {
            return 20;
        }
        if (key.startsWith("prop.")) {
            return 30;
        }
        if ("id".equals(key) || "source".equals(key) || "target".equals(key)) {
            return 40;
        }
        return 0;
    }

    static Predicate<Element> compileElementPredicate(
            CompilationContext context,
            String sourceName,
            List<GrrrrreatParser.SelectorExpressionContext> selectors
    ) {
        List<Predicate<Element>> parts = new ArrayList<>();
        for (GrrrrreatParser.SelectorExpressionContext selector : selectors) {
            Predicate<Element> term = compileElementSelectorTerm(context, sourceName, selector);
            if (term != null) {
                parts.add(term);
            }
        }
        return element -> parts.stream().allMatch(predicate -> predicate.test(element));
    }

    private static Predicate<Element> compileElementSelectorTerm(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.SelectorExpressionContext selector
    ) {
        String key = selector.key.getText();
        Object value = SyntaxUtilities.parseValue(selector.value);
        SourceSpan valueSpan = SyntaxUtilities.spanOf(sourceName, selector.value);
        if ("kind".equals(key) && value != null) {
            String kindName = value.toString();
            validateElementKindInSelector(context, kindName, valueSpan);
            return element -> element.kind().equals(kindName);
        }
        if ("tag".equals(key) && value != null) {
            String tagName = value.toString();
            return element -> element.hasTag(tagName);
        }
        if ("id".equals(key) && value != null) {
            String targetId = value.toString();
            context.symbols.addReference(SymbolKind.ELEMENT, targetId, valueSpan);
            return element -> element.id().equals(targetId);
        }
        if (key.startsWith("prop.")) {
            String propertyKey = key.substring("prop.".length());
            return element -> Objects.equals(element.property(propertyKey), value);
        }
        return null;
    }

    private static void validateElementKindInSelector(
            CompilationContext context,
            String kindName,
            SourceSpan valueSpan
    ) {
        if (context.elementKinds.isEmpty()) {
            return;
        }
        if (context.elementKinds.containsKey(kindName)) {
            context.symbols.addReference(SymbolKind.ELEMENT_KIND, kindName, valueSpan);
        } else {
            context.reportUnknownElementKind(kindName, kindName, valueSpan, " in selector");
        }
    }

    static Predicate<Relationship> compileEdgePredicate(
            CompilationContext context,
            String sourceName,
            List<GrrrrreatParser.SelectorExpressionContext> selectors
    ) {
        List<Predicate<Relationship>> parts = new ArrayList<>();
        for (GrrrrreatParser.SelectorExpressionContext selector : selectors) {
            Predicate<Relationship> term = compileEdgeSelectorTerm(context, sourceName, selector);
            if (term != null) {
                parts.add(term);
            }
        }
        return relationship -> parts.stream().allMatch(predicate -> predicate.test(relationship));
    }

    private static Predicate<Relationship> compileEdgeSelectorTerm(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.SelectorExpressionContext selector
    ) {
        String key = selector.key.getText();
        Object value = SyntaxUtilities.parseValue(selector.value);
        SourceSpan valueSpan = SyntaxUtilities.spanOf(sourceName, selector.value);
        if ("kind".equals(key) && value != null) {
            String relationKindName = value.toString();
            validateRelationKindInSelector(context, relationKindName, valueSpan);
            return relationship -> relationship.kind().equals(relationKindName);
        }
        if ("tag".equals(key) && value != null) {
            String tagName = value.toString();
            return relationship -> relationship.hasTag(tagName);
        }
        if ("source".equals(key) && value != null) {
            String sourceId = value.toString();
            context.symbols.addReference(SymbolKind.ELEMENT, sourceId, valueSpan);
            return relationship -> relationship.source().id().equals(sourceId);
        }
        if ("target".equals(key) && value != null) {
            String targetId = value.toString();
            context.symbols.addReference(SymbolKind.ELEMENT, targetId, valueSpan);
            return relationship -> relationship.target().id().equals(targetId);
        }
        if (key.startsWith("prop.")) {
            String propertyKey = key.substring("prop.".length());
            return relationship -> Objects.equals(relationship.property(propertyKey), value);
        }
        return null;
    }

    private static void validateRelationKindInSelector(
            CompilationContext context,
            String relationKindName,
            SourceSpan valueSpan
    ) {
        if (context.relationKinds.isEmpty() || "relatesTo".equals(relationKindName)) {
            return;
        }
        if (context.relationKinds.containsKey(relationKindName)) {
            context.symbols.addReference(SymbolKind.RELATION_KIND, relationKindName, valueSpan);
        } else {
            context.reportUnknownRelationKind(relationKindName, relationKindName, valueSpan, " in selector");
        }
    }
}
