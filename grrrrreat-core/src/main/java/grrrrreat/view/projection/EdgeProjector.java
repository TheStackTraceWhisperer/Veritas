package grrrrreat.view.projection;

import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.Relationship;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ViewSpecification;
import grrrrreat.view.style.EdgeStyle;
import grrrrreat.view.style.EdgeStyleRule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Resolves direct edges between visible nodes and implied rolled-up edges from hidden descendants.
 */
final class EdgeProjector {

    private EdgeProjector() {
    }

    static List<ResolvedEdge> projectEdges(
            Model model,
            ViewSpecification specification,
            Set<String> selectedIds,
            List<EdgeStyleRule> orderedEdgeRules
    ) {
        List<ResolvedEdge> edges = new ArrayList<>();
        Predicate<Relationship> edgeFilter = specification.edgeFilter();
        Function<Relationship, String> edgeLabelFormatter = specification.edgeLabelFormatter();

        for (Relationship relationship : model.relationships()) {
            if (edgeFilter.test(relationship)) {
                ResolvedEdge directEdge =
                        projectDirectEdge(relationship, selectedIds, orderedEdgeRules, edgeLabelFormatter);
                if (directEdge != null) {
                    edges.add(directEdge);
                }
            }
        }
        if (specification.impliedRelationships()) {
            addImpliedEdges(model, specification, selectedIds, orderedEdgeRules, edgeFilter, edgeLabelFormatter, edges);
        }
        return edges;
    }

    private static ResolvedEdge projectDirectEdge(
            Relationship relationship,
            Set<String> selectedIds,
            List<EdgeStyleRule> orderedEdgeRules,
            Function<Relationship, String> edgeLabelFormatter
    ) {
        String sourceId = relationship.source().id();
        String targetId = relationship.target().id();
        if (!selectedIds.contains(sourceId) || !selectedIds.contains(targetId) || sourceId.equals(targetId)) {
            return null;
        }
        String label = safeLabel(edgeLabelFormatter.apply(relationship), relationship.label());
        EdgeStyle style = StyleResolver.resolveEdgeStyle(relationship, orderedEdgeRules);
        return new ResolvedEdge(
                relationship.id(),
                sourceId,
                targetId,
                relationship.kind(),
                label,
                relationship.directed(),
                false,
                List.of(relationship),
                style,
                Map.of()
        );
    }

    private static void addImpliedEdges(
            Model model,
            ViewSpecification specification,
            Set<String> selectedIds,
            List<EdgeStyleRule> orderedEdgeRules,
            Predicate<Relationship> edgeFilter,
            Function<Relationship, String> edgeLabelFormatter,
            List<ResolvedEdge> edges
    ) {
        Map<String, List<Relationship>> impliedBuckets = new LinkedHashMap<>();
        Map<String, Element[]> bucketEndpoints = new LinkedHashMap<>();
        collectImpliedBuckets(model, selectedIds, edgeFilter, impliedBuckets, bucketEndpoints);
        for (Map.Entry<String, List<Relationship>> entry : impliedBuckets.entrySet()) {
            aggregateImpliedBucket(
                    specification, orderedEdgeRules, edgeLabelFormatter,
                    bucketEndpoints.get(entry.getKey()), entry.getValue(), edges);
        }
    }

    private static void collectImpliedBuckets(
            Model model,
            Set<String> selectedIds,
            Predicate<Relationship> edgeFilter,
            Map<String, List<Relationship>> impliedBuckets,
            Map<String, Element[]> bucketEndpoints
    ) {
        for (Relationship relationship : model.relationships()) {
            if (!edgeFilter.test(relationship)) {
                continue;
            }
            if (selectedIds.contains(relationship.source().id())
                    && selectedIds.contains(relationship.target().id())) {
                continue;
            }
            Element visibleSource = nearestVisibleRepresentative(relationship.source(), selectedIds);
            Element visibleTarget = nearestVisibleRepresentative(relationship.target(), selectedIds);
            if (!areValidImpliedEndpoints(visibleSource, visibleTarget)) {
                continue;
            }
            String pairKey = visibleSource.id() + "->" + visibleTarget.id();
            impliedBuckets.computeIfAbsent(pairKey, ignoredKey -> new ArrayList<>()).add(relationship);
            bucketEndpoints.putIfAbsent(pairKey, new Element[]{visibleSource, visibleTarget});
        }
    }

    private static boolean areValidImpliedEndpoints(Element visibleSource, Element visibleTarget) {
        if (visibleSource == null || visibleTarget == null || visibleSource.id().equals(visibleTarget.id())) {
            return false;
        }
        return !visibleSource.isAncestorOf(visibleTarget) && !visibleTarget.isAncestorOf(visibleSource);
    }

    private static void aggregateImpliedBucket(
            ViewSpecification specification,
            List<EdgeStyleRule> orderedEdgeRules,
            Function<Relationship, String> edgeLabelFormatter,
            Element[] endpoints,
            List<Relationship> group,
            List<ResolvedEdge> edges
    ) {
        List<ResolvedEdge> aggregated =
                specification.impliedStrategy().aggregate(endpoints[0], endpoints[1], group, edgeLabelFormatter);
        if (aggregated == null) {
            return;
        }
        for (ResolvedEdge edge : aggregated) {
            edges.add(edge.withStyle(resolveAggregatedEdgeStyle(edge, orderedEdgeRules)));
        }
    }

    private static EdgeStyle resolveAggregatedEdgeStyle(ResolvedEdge edge, List<EdgeStyleRule> orderedEdgeRules) {
        if (edge.sourceRelationships().isEmpty()) {
            return edge.style();
        }
        EdgeStyle cascaded = StyleResolver.resolveEdgeStyle(edge.sourceRelationships().getFirst(), orderedEdgeRules);
        return cascaded.merge(edge.style());
    }

    private static Element nearestVisibleRepresentative(Element element, Set<String> selectedIds) {
        Element cursor = element;
        while (cursor != null) {
            if (selectedIds.contains(cursor.id())) {
                return cursor;
            }
            cursor = cursor.parent();
        }
        return null;
    }

    private static String safeLabel(String candidate, String fallback) {
        return candidate == null ? (fallback == null ? "" : fallback) : candidate;
    }
}
