package grrrrreat.view;

import grrrrreat.extension.DefaultImpliedRelationshipStrategy;
import grrrrreat.extension.ImpliedRelationshipStrategy;
import grrrrreat.extension.ViewTransform;
import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.style.EdgeStyleRule;
import grrrrreat.view.style.StyleRule;
import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Declarative specification of a diagram view before projection against a {@link grrrrreat.model.Model}.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record ViewSpecification(
        String key,
        String title,
        String description,
        String themeName,
        String viewer,
        boolean animateEdges,
        LayoutConfiguration layout,
        @Singular List<SelectionStep> selectionSteps,
        boolean includeAncestors,
        boolean collapseClusters,
        boolean impliedRelationships,
        Predicate<Relationship> edgeFilter,
        Function<Element, String> nodeLabelFormatter,
        Function<Relationship, String> edgeLabelFormatter,
        @Singular List<StyleRule> nodeStyleRules,
        @Singular List<EdgeStyleRule> edgeStyleRules,
        ImpliedRelationshipStrategy impliedStrategy,
        @Singular List<ViewTransform> viewTransforms,
        @Singular Map<String, Object> extensions
) {
    public ViewSpecification {
        Objects.requireNonNull(key, "key must not be null");
        description = description == null ? "" : description;
        layout = layout == null ? LayoutConfiguration.DEFAULT : layout;
        selectionSteps = List.copyOf(selectionSteps == null ? List.of() : selectionSteps);
        edgeFilter = edgeFilter == null ? relationship -> true : edgeFilter;
        nodeLabelFormatter = nodeLabelFormatter == null ? Element::name : nodeLabelFormatter;
        edgeLabelFormatter = edgeLabelFormatter == null ? Relationship::label : edgeLabelFormatter;
        nodeStyleRules = List.copyOf(nodeStyleRules == null ? List.of() : nodeStyleRules);
        edgeStyleRules = List.copyOf(edgeStyleRules == null ? List.of() : edgeStyleRules);
        impliedStrategy = impliedStrategy == null ? new DefaultImpliedRelationshipStrategy() : impliedStrategy;
        viewTransforms = List.copyOf(viewTransforms == null ? List.of() : viewTransforms);
        extensions = Collections.unmodifiableMap(new LinkedHashMap<>(extensions == null ? Map.of() : extensions));
    }

    public static Builder builder(String key) {
        return new Builder().key(key);
    }

    public static class Builder {
        private boolean impliedRelationships = true;
    }
}
