package grrrrreat.view.style;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A reusable collection of canvas, element, and edge style rules.
 */
public final class Theme {

    private final String name;
    private final CanvasStyle canvas;
    private final List<StyleRule> nodeRules;
    private final List<EdgeStyleRule> edgeRules;

    private Theme(Builder builder) {
        this.name = Objects.requireNonNull(builder.name, "name must not be null");
        this.canvas = builder.canvas == null ? CanvasStyle.builder().build() : builder.canvas;
        this.nodeRules = List.copyOf(builder.nodeRules);
        this.edgeRules = List.copyOf(builder.edgeRules);
    }

    public static Builder builder(String name) {
        return new Builder(name);
    }

    public String name() {
        return name;
    }

    public CanvasStyle canvas() {
        return canvas;
    }

    public List<StyleRule> nodeRules() {
        return nodeRules;
    }

    public List<EdgeStyleRule> edgeRules() {
        return edgeRules;
    }

    public Theme merge(Theme overlay) {
        if (overlay == null) {
            return this;
        }
        Builder builder = builder(overlay.name);
        builder.canvas = this.canvas.merge(overlay.canvas);
        builder.nodeRules.addAll(this.nodeRules);
        builder.nodeRules.addAll(overlay.nodeRules);
        builder.edgeRules.addAll(this.edgeRules);
        builder.edgeRules.addAll(overlay.edgeRules);
        return builder.build();
    }

    public static final class Builder {
        private final String name;
        private CanvasStyle canvas = CanvasStyle.builder().build();
        private final List<StyleRule> nodeRules = new ArrayList<>();
        private final List<EdgeStyleRule> edgeRules = new ArrayList<>();

        private Builder(String name) {
            this.name = name;
        }

        public Builder canvas(CanvasStyle canvas) {
            if (canvas != null) {
                this.canvas = this.canvas.merge(canvas);
            }
            return this;
        }

        public Builder nodeRule(StyleRule rule) {
            if (rule != null) {
                this.nodeRules.add(rule);
            }
            return this;
        }

        public Builder edgeRule(EdgeStyleRule rule) {
            if (rule != null) {
                this.edgeRules.add(rule);
            }
            return this;
        }

        public Theme build() {
            return new Theme(this);
        }
    }
}
