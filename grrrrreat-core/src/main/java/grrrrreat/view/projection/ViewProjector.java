package grrrrreat.view.projection;

import grrrrreat.extension.ViewTransform;
import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ResolvedNode;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSpecification;
import grrrrreat.view.style.CanvasStyle;
import grrrrreat.view.style.EdgeStyleRule;
import grrrrreat.view.style.StyleRule;
import grrrrreat.view.style.Theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Projects a {@link ViewSpecification} against a {@link Model} to produce a deterministic {@link ResolvedView}.
 */
public final class ViewProjector {

    public ResolvedView project(
            Model model,
            ViewSpecification specification,
            Map<String, Theme> themes,
            String defaultThemeName,
            List<ViewTransform> globalTransforms
    ) {
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(specification, "specification must not be null");

        Set<String> selectedIds = ElementSelector.selectIds(model, specification);
        List<Element> orderedSelected = collectOrderedSelectedElements(model, selectedIds);
        Map<String, String> parentNodeById = mapParentNodeIds(orderedSelected, selectedIds);
        Set<String> clusterParentIds = findClusterParentIds(parentNodeById);

        Theme theme = StyleResolver.resolveTheme(
                themes, specification.themeName() != null ? specification.themeName() : defaultThemeName);
        CanvasStyle canvasStyle = CanvasStyle.DEFAULT.merge(theme != null ? theme.canvas() : null);
        List<StyleRule> orderedNodeRules = StyleResolver.orderedNodeRules(theme, specification);
        List<EdgeStyleRule> orderedEdgeRules = StyleResolver.orderedEdgeRules(theme, specification);

        List<ResolvedNode> resolvedNodes =
                buildResolvedNodes(specification, orderedSelected, parentNodeById, clusterParentIds, orderedNodeRules);
        List<ResolvedEdge> resolvedEdges =
                EdgeProjector.projectEdges(model, specification, selectedIds, orderedEdgeRules);

        ResolvedView view = new ResolvedView(
                specification.key(),
                specification.title(),
                specification.description(),
                specification.viewer(),
                specification.animateEdges(),
                specification.layout(),
                canvasStyle,
                resolvedNodes,
                resolvedEdges,
                specification.extensions()
        );
        view = applyTransforms(view, model, globalTransforms);
        return applyTransforms(view, model, specification.viewTransforms());
    }

    private static List<Element> collectOrderedSelectedElements(Model model, Set<String> selectedIds) {
        List<Element> orderedSelected = new ArrayList<>();
        for (Element element : model.elements()) {
            if (selectedIds.contains(element.id())) {
                orderedSelected.add(element);
            }
        }
        return orderedSelected;
    }

    private static Map<String, String> mapParentNodeIds(List<Element> orderedSelected, Set<String> selectedIds) {
        Map<String, String> parentNodeById = new LinkedHashMap<>();
        for (Element element : orderedSelected) {
            parentNodeById.put(element.id(), nearestSelectedAncestor(element, selectedIds));
        }
        return parentNodeById;
    }

    private static Set<String> findClusterParentIds(Map<String, String> parentNodeById) {
        Set<String> clusterParents = new LinkedHashSet<>();
        for (String parentNodeId : parentNodeById.values()) {
            if (parentNodeId != null) {
                clusterParents.add(parentNodeId);
            }
        }
        return clusterParents;
    }

    private static List<ResolvedNode> buildResolvedNodes(
            ViewSpecification specification,
            List<Element> orderedSelected,
            Map<String, String> parentNodeById,
            Set<String> clusterParentIds,
            List<StyleRule> orderedNodeRules
    ) {
        Function<Element, String> nodeLabelFormatter = specification.nodeLabelFormatter();
        List<ResolvedNode> resolvedNodes = new ArrayList<>(orderedSelected.size());
        for (Element element : orderedSelected) {
            resolvedNodes.add(buildResolvedNode(
                    specification, element, parentNodeById, clusterParentIds, orderedNodeRules, nodeLabelFormatter));
        }
        return resolvedNodes;
    }

    private static ResolvedNode buildResolvedNode(
            ViewSpecification specification,
            Element element,
            Map<String, String> parentNodeById,
            Set<String> clusterParentIds,
            List<StyleRule> orderedNodeRules,
            Function<Element, String> nodeLabelFormatter
    ) {
        boolean isCluster = clusterParentIds.contains(element.id()) && !specification.collapseClusters();
        String candidateLabel = nodeLabelFormatter.apply(element);
        String label = candidateLabel == null ? element.name() : candidateLabel;
        return new ResolvedNode(
                element.id(),
                element,
                parentNodeById.get(element.id()),
                isCluster,
                label,
                element.kind(),
                StyleResolver.resolveNodeStyle(element, orderedNodeRules),
                Map.of()
        );
    }

    private static String nearestSelectedAncestor(Element element, Set<String> selectedIds) {
        Element cursor = element.parent();
        while (cursor != null) {
            if (selectedIds.contains(cursor.id())) {
                return cursor.id();
            }
            cursor = cursor.parent();
        }
        return null;
    }

    private static ResolvedView applyTransforms(ResolvedView view, Model model, List<ViewTransform> transforms) {
        if (transforms == null) {
            return view;
        }
        ResolvedView current = view;
        for (ViewTransform transform : transforms) {
            if (transform != null) {
                current = transform.transform(current, model);
            }
        }
        return current;
    }
}
