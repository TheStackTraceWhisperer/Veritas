package grrrrreat.extension;

import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.style.EdgeStyle;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Default {@link ImpliedRelationshipStrategy} that groups underlying relationships by
 * {@code (visibleSource, visibleTarget, kind)} and joins distinct non-blank labels.
 */
public final class DefaultImpliedRelationshipStrategy implements ImpliedRelationshipStrategy {

    @Override
    public List<ResolvedEdge> aggregate(
            Element visibleSource,
            Element visibleTarget,
            List<Relationship> underlying,
            Function<Relationship, String> labelFormatter
    ) {
        if (underlying == null || underlying.isEmpty()) {
            return List.of();
        }
        Map<String, List<Relationship>> byKind = groupRelationshipsByKind(underlying);
        List<ResolvedEdge> result = new ArrayList<>(byKind.size());
        for (Map.Entry<String, List<Relationship>> entry : byKind.entrySet()) {
            result.add(buildAggregatedEdge(
                    visibleSource, visibleTarget, entry.getKey(), entry.getValue(), labelFormatter));
        }
        return result;
    }

    private static Map<String, List<Relationship>> groupRelationshipsByKind(List<Relationship> underlying) {
        Map<String, List<Relationship>> byKind = new LinkedHashMap<>();
        for (Relationship relationship : underlying) {
            byKind.computeIfAbsent(relationship.kind(), ignoredKey -> new ArrayList<>()).add(relationship);
        }
        return byKind;
    }

    private static ResolvedEdge buildAggregatedEdge(
            Element visibleSource,
            Element visibleTarget,
            String kind,
            List<Relationship> group,
            Function<Relationship, String> labelFormatter
    ) {
        Set<String> labels = new LinkedHashSet<>();
        boolean directed = false;
        for (Relationship relationship : group) {
            directed = directed || relationship.directed();
            String formatted = labelFormatter != null ? labelFormatter.apply(relationship) : relationship.label();
            if (formatted != null && !formatted.isBlank()) {
                labels.add(formatted.trim());
            }
        }
        String edgeId = "implied:" + visibleSource.id() + "->" + visibleTarget.id() + ":" + kind;
        return new ResolvedEdge(
                edgeId,
                visibleSource.id(),
                visibleTarget.id(),
                kind,
                String.join(", ", labels),
                directed,
                true,
                group,
                EdgeStyle.EMPTY,
                Map.of("aggregatedCount", group.size())
        );
    }
}
