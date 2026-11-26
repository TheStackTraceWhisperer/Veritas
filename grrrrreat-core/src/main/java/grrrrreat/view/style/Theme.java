package grrrrreat.view.style;

import lombok.Singular;
import lombok.With;

import java.util.List;
import java.util.Objects;

/**
 * A reusable collection of canvas, element, and edge style rules.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record Theme(
        String name,
        CanvasStyle canvas,
        @Singular List<StyleRule> nodeRules,
        @Singular List<EdgeStyleRule> edgeRules
) {
    public Theme {
        Objects.requireNonNull(name, "name must not be null");
        canvas = canvas == null ? CanvasStyle.builder().build() : canvas;
        nodeRules = List.copyOf(nodeRules == null ? List.of() : nodeRules);
        edgeRules = List.copyOf(edgeRules == null ? List.of() : edgeRules);
    }

    public static Builder builder(String name) {
        return new Builder().name(name);
    }

    public Theme merge(Theme overlay) {
        if (overlay == null) {
            return this;
        }
        return builder(overlay.name)
                .canvas(canvas.merge(overlay.canvas))
                .nodeRules(nodeRules)
                .nodeRules(overlay.nodeRules)
                .edgeRules(edgeRules)
                .edgeRules(overlay.edgeRules)
                .build();
    }

    public static class Builder {
        private CanvasStyle canvas = CanvasStyle.builder().build();

        public Builder canvas(CanvasStyle canvas) {
            if (canvas != null) {
                this.canvas = this.canvas.merge(canvas);
            }
            return this;
        }
    }
}
