package grrrrreat.extension;

import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.ResolvedEdge;

import java.util.List;
import java.util.function.Function;

/**
 * Aggregates underlying model {@link Relationship}s between hidden descendants onto visible ancestor nodes.
 */
@FunctionalInterface
public interface ImpliedRelationshipStrategy {

    List<ResolvedEdge> aggregate(
            Element visibleSource,
            Element visibleTarget,
            List<Relationship> underlying,
            Function<Relationship, String> labelFormatter
    );
}
