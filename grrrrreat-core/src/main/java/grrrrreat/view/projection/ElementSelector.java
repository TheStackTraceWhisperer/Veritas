package grrrrreat.view.projection;

import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Relationship;
import grrrrreat.view.SelectionStep;
import grrrrreat.view.ViewSpecification;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Evaluates {@link SelectionStep}s, scope traversal, neighbor expansion, and ancestor inclusion
 * against a {@link Model}.
 */
final class ElementSelector {

    private ElementSelector() {
    }

    static Set<String> selectIds(Model model, ViewSpecification specification) {
        Set<String> selected = new LinkedHashSet<>();
        if (specification.selectionSteps().isEmpty()) {
            selectAllElementIds(model, selected);
        } else {
            for (SelectionStep step : specification.selectionSteps()) {
                applySelectionStep(model, specification, selected, step);
            }
        }
        return specification.includeAncestors() ? includeAncestors(model, selected) : selected;
    }

    private static void selectAllElementIds(Model model, Set<String> selected) {
        for (Element element : model.elements()) {
            selected.add(element.id());
        }
    }

    private static void applySelectionStep(
            Model model,
            ViewSpecification specification,
            Set<String> selected,
            SelectionStep step
    ) {
        switch (step) {
            case SelectionStep.IncludeAll ignored -> selectAllElementIds(model, selected);
            case SelectionStep.IncludePredicate includePredicate ->
                    applyIncludePredicate(model, selected, includePredicate);
            case SelectionStep.ExcludePredicate excludePredicate ->
                    applyExcludePredicate(model, selected, excludePredicate);
            case SelectionStep.Scope scope -> applyScope(model, specification, selected, scope);
            case SelectionStep.IncludeNeighbors neighbors ->
                    expandNeighbors(model, specification, selected, neighbors.depth());
        }
    }

    private static void applyIncludePredicate(
            Model model,
            Set<String> selected,
            SelectionStep.IncludePredicate includePredicate
    ) {
        for (Element element : model.elements()) {
            if (includePredicate.predicate().test(element)) {
                selected.add(element.id());
            }
        }
    }

    private static void applyExcludePredicate(
            Model model,
            Set<String> selected,
            SelectionStep.ExcludePredicate excludePredicate
    ) {
        List<String> toRemove = new ArrayList<>();
        for (String id : selected) {
            if (excludePredicate.predicate().test(model.element(id))) {
                toRemove.add(id);
            }
        }
        toRemove.forEach(selected::remove);
    }

    private static void applyScope(
            Model model,
            ViewSpecification specification,
            Set<String> selected,
            SelectionStep.Scope scope
    ) {
        Element root = model.findElement(scope.elementId())
                .orElseThrow(() -> new ModelDslException(
                        "View '" + specification.key() + "' scope references unknown element id '"
                                + scope.elementId() + "'"
                ));
        collectScope(root, scope.depth(), 0, selected);
    }

    private static Set<String> includeAncestors(Model model, Set<String> selected) {
        Set<String> withAncestors = new LinkedHashSet<>(selected);
        for (String id : selected) {
            for (Element ancestor : model.element(id).ancestors()) {
                withAncestors.add(ancestor.id());
            }
        }
        return withAncestors;
    }

    private static void collectScope(Element current, int maxDepth, int currentDepth, Set<String> selectedIds) {
        selectedIds.add(current.id());
        if (maxDepth >= 0 && currentDepth >= maxDepth) {
            return;
        }
        for (Element child : current.children()) {
            collectScope(child, maxDepth, currentDepth + 1, selectedIds);
        }
    }

    private static void expandNeighbors(
            Model model,
            ViewSpecification specification,
            Set<String> selected,
            int depth
    ) {
        if (depth <= 0) {
            return;
        }
        for (int hop = 0; hop < depth; hop++) {
            Set<String> newlyAdded = expandOneNeighborHop(model, specification, selected);
            if (newlyAdded.isEmpty()) {
                break;
            }
            selected.addAll(newlyAdded);
        }
    }

    private static Set<String> expandOneNeighborHop(
            Model model,
            ViewSpecification specification,
            Set<String> selected
    ) {
        Set<String> frontier = buildNeighborFrontier(model, specification, selected);
        Predicate<Relationship> edgeFilter = specification.edgeFilter();
        Set<String> newlyAdded = new LinkedHashSet<>();
        for (Relationship relationship : model.relationships()) {
            if (edgeFilter.test(relationship)) {
                addCrossBoundaryNeighbor(relationship, frontier, selected, newlyAdded);
            }
        }
        return newlyAdded;
    }

    private static Set<String> buildNeighborFrontier(
            Model model,
            ViewSpecification specification,
            Set<String> selected
    ) {
        Set<String> frontier = new LinkedHashSet<>(selected);
        if (!specification.impliedRelationships()) {
            return frontier;
        }
        for (String id : selected) {
            for (Element descendant : model.element(id).descendants()) {
                frontier.add(descendant.id());
            }
        }
        return frontier;
    }

    private static void addCrossBoundaryNeighbor(
            Relationship relationship,
            Set<String> frontier,
            Set<String> selected,
            Set<String> newlyAdded
    ) {
        String sourceId = relationship.source().id();
        String targetId = relationship.target().id();
        if (frontier.contains(sourceId) && !frontier.contains(targetId)
                && !isDescendantOfAny(relationship.target(), selected)) {
            newlyAdded.add(targetId);
        } else if (frontier.contains(targetId) && !frontier.contains(sourceId)
                && !isDescendantOfAny(relationship.source(), selected)) {
            newlyAdded.add(sourceId);
        }
    }

    private static boolean isDescendantOfAny(Element candidate, Set<String> ancestorIds) {
        Element cursor = candidate.parent();
        while (cursor != null) {
            if (ancestorIds.contains(cursor.id())) {
                return true;
            }
            cursor = cursor.parent();
        }
        return false;
    }
}
