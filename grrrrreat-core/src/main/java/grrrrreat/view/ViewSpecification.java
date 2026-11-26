package grrrrreat.view;

import grrrrreat.extension.DefaultImpliedRelationshipStrategy;
import grrrrreat.extension.ImpliedRelationshipStrategy;
import grrrrreat.extension.ViewTransform;
import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.style.EdgeStyleRule;
import grrrrreat.view.style.StyleRule;

import java.util.ArrayList;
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
public final class ViewSpecification {

    private final String key;
    private final String title;
    private final String description;
    private final String themeName;
    private final String viewer;
    private final boolean animateEdges;
    private final LayoutConfiguration layout;
    private final List<SelectionStep> selectionSteps;
    private final boolean includeAncestors;
    private final boolean collapseClusters;
    private final boolean impliedRelationships;
    private final Predicate<Relationship> edgeFilter;
    private final Function<Element, String> nodeLabelFormatter;
    private final Function<Relationship, String> edgeLabelFormatter;
    private final List<StyleRule> nodeStyleRules;
    private final List<EdgeStyleRule> edgeStyleRules;
    private final ImpliedRelationshipStrategy impliedStrategy;
    private final List<ViewTransform> viewTransforms;
    private final Map<String, Object> extensions;

    private ViewSpecification(Builder builder) {
        this.key = Objects.requireNonNull(builder.key, "key must not be null");
        this.title = builder.title;
        this.description = builder.description == null ? "" : builder.description;
        this.themeName = builder.themeName;
        this.viewer = builder.viewer;
        this.animateEdges = builder.animateEdges;
        this.layout = builder.layout == null ? LayoutConfiguration.DEFAULT : builder.layout;
        this.selectionSteps = List.copyOf(builder.selectionSteps);
        this.includeAncestors = builder.includeAncestors;
        this.collapseClusters = builder.collapseClusters;
        this.impliedRelationships = builder.impliedRelationships;
        this.edgeFilter = builder.edgeFilter;
        this.nodeLabelFormatter = builder.nodeLabelFormatter;
        this.edgeLabelFormatter = builder.edgeLabelFormatter;
        this.nodeStyleRules = List.copyOf(builder.nodeStyleRules);
        this.edgeStyleRules = List.copyOf(builder.edgeStyleRules);
        this.impliedStrategy = builder.impliedStrategy == null
                ? new DefaultImpliedRelationshipStrategy()
                : builder.impliedStrategy;
        this.viewTransforms = List.copyOf(builder.viewTransforms);
        this.extensions = Collections.unmodifiableMap(new LinkedHashMap<>(builder.extensions));
    }

    public static Builder builder(String key) {
        return new Builder(key);
    }

    public String key() {
        return key;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public String themeName() {
        return themeName;
    }

    public String viewer() {
        return viewer;
    }

    public boolean animateEdges() {
        return animateEdges;
    }

    public LayoutConfiguration layout() {
        return layout;
    }

    public List<SelectionStep> selectionSteps() {
        return selectionSteps;
    }

    public boolean includeAncestors() {
        return includeAncestors;
    }

    public boolean collapseClusters() {
        return collapseClusters;
    }

    public boolean impliedRelationships() {
        return impliedRelationships;
    }

    public Predicate<Relationship> edgeFilter() {
        return edgeFilter;
    }

    public Function<Element, String> nodeLabelFormatter() {
        return nodeLabelFormatter;
    }

    public Function<Relationship, String> edgeLabelFormatter() {
        return edgeLabelFormatter;
    }

    public List<StyleRule> nodeStyleRules() {
        return nodeStyleRules;
    }

    public List<EdgeStyleRule> edgeStyleRules() {
        return edgeStyleRules;
    }

    public ImpliedRelationshipStrategy impliedStrategy() {
        return impliedStrategy;
    }

    public List<ViewTransform> viewTransforms() {
        return viewTransforms;
    }

    public Map<String, Object> extensions() {
        return extensions;
    }

    public static final class Builder {
        private final String key;
        private String title;
        private String description = "";
        private String themeName;
        private String viewer;
        private boolean animateEdges = false;
        private LayoutConfiguration layout = LayoutConfiguration.DEFAULT;
        private final List<SelectionStep> selectionSteps = new ArrayList<>();
        private boolean includeAncestors = false;
        private boolean collapseClusters = false;
        private boolean impliedRelationships = true;
        private Predicate<Relationship> edgeFilter = relationship -> true;
        private Function<Element, String> nodeLabelFormatter = Element::name;
        private Function<Relationship, String> edgeLabelFormatter = Relationship::label;
        private final List<StyleRule> nodeStyleRules = new ArrayList<>();
        private final List<EdgeStyleRule> edgeStyleRules = new ArrayList<>();
        private ImpliedRelationshipStrategy impliedStrategy = new DefaultImpliedRelationshipStrategy();
        private final List<ViewTransform> viewTransforms = new ArrayList<>();
        private final Map<String, Object> extensions = new LinkedHashMap<>();

        private Builder(String key) {
            this.key = key;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder themeName(String themeName) {
            this.themeName = themeName;
            return this;
        }

        public Builder viewer(String viewer) {
            this.viewer = viewer;
            return this;
        }

        public Builder animateEdges(boolean animateEdges) {
            this.animateEdges = animateEdges;
            return this;
        }

        public Builder layout(LayoutConfiguration layout) {
            if (layout != null) {
                this.layout = layout;
            }
            return this;
        }

        public Builder addSelectionStep(SelectionStep step) {
            if (step != null) {
                this.selectionSteps.add(step);
            }
            return this;
        }

        public Builder includeAncestors(boolean includeAncestors) {
            this.includeAncestors = includeAncestors;
            return this;
        }

        public Builder collapseClusters(boolean collapseClusters) {
            this.collapseClusters = collapseClusters;
            return this;
        }

        public Builder impliedRelationships(boolean impliedRelationships) {
            this.impliedRelationships = impliedRelationships;
            return this;
        }

        public Builder edgeFilter(Predicate<Relationship> edgeFilter) {
            if (edgeFilter != null) {
                this.edgeFilter = edgeFilter;
            }
            return this;
        }

        public Builder nodeLabelFormatter(Function<Element, String> formatter) {
            if (formatter != null) {
                this.nodeLabelFormatter = formatter;
            }
            return this;
        }

        public Builder edgeLabelFormatter(Function<Relationship, String> formatter) {
            if (formatter != null) {
                this.edgeLabelFormatter = formatter;
            }
            return this;
        }

        public Builder addNodeStyleRule(StyleRule rule) {
            if (rule != null) {
                this.nodeStyleRules.add(rule);
            }
            return this;
        }

        public Builder addEdgeStyleRule(EdgeStyleRule rule) {
            if (rule != null) {
                this.edgeStyleRules.add(rule);
            }
            return this;
        }

        public Builder impliedStrategy(ImpliedRelationshipStrategy strategy) {
            if (strategy != null) {
                this.impliedStrategy = strategy;
            }
            return this;
        }

        public Builder addViewTransform(ViewTransform transform) {
            if (transform != null) {
                this.viewTransforms.add(transform);
            }
            return this;
        }

        public Builder extension(String key, Object value) {
            if (key != null) {
                this.extensions.put(key, value);
            }
            return this;
        }

        public ViewSpecification build() {
            return new ViewSpecification(this);
        }
    }
}
