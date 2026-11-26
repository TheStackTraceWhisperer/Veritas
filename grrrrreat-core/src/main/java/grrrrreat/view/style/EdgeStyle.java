package grrrrreat.view.style;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Visual style properties for an edge in a {@link grrrrreat.view.ResolvedView}.
 */
public final class EdgeStyle {

    public static final EdgeStyle EMPTY = builder().build();

    private final String stroke;
    private final String color;
    private final Double strokeWidth;
    private final Boolean dashed;
    private final String arrowHead;
    private final String routing;
    private final Boolean animated;
    private final Map<String, Object> extra;

    private EdgeStyle(Builder builder) {
        this.stroke = builder.stroke;
        this.color = builder.color;
        this.strokeWidth = builder.strokeWidth;
        this.dashed = builder.dashed;
        this.arrowHead = builder.arrowHead;
        this.routing = builder.routing;
        this.animated = builder.animated;
        this.extra = Collections.unmodifiableMap(new LinkedHashMap<>(builder.extra));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String stroke() {
        return stroke;
    }

    public String color() {
        return color;
    }

    public Double strokeWidth() {
        return strokeWidth;
    }

    public Boolean dashed() {
        return dashed;
    }

    public String arrowHead() {
        return arrowHead;
    }

    public String routing() {
        return routing;
    }

    public Boolean animated() {
        return animated;
    }

    public Map<String, Object> extra() {
        return extra;
    }

    public EdgeStyle merge(EdgeStyle override) {
        if (override == null) {
            return this;
        }
        Builder builder = new Builder();
        builder.stroke = override.stroke != null ? override.stroke : this.stroke;
        builder.color = override.color != null ? override.color : this.color;
        builder.strokeWidth = override.strokeWidth != null ? override.strokeWidth : this.strokeWidth;
        builder.dashed = override.dashed != null ? override.dashed : this.dashed;
        builder.arrowHead = override.arrowHead != null ? override.arrowHead : this.arrowHead;
        builder.routing = override.routing != null ? override.routing : this.routing;
        builder.animated = override.animated != null ? override.animated : this.animated;
        builder.extra.putAll(this.extra);
        builder.extra.putAll(override.extra);
        return builder.build();
    }

    public static final class Builder {
        private String stroke;
        private String color;
        private Double strokeWidth;
        private Boolean dashed;
        private String arrowHead;
        private String routing;
        private Boolean animated;
        private final Map<String, Object> extra = new LinkedHashMap<>();

        public Builder stroke(String stroke) {
            this.stroke = stroke;
            return this;
        }

        public Builder color(String color) {
            this.color = color;
            return this;
        }

        public Builder strokeWidth(Double strokeWidth) {
            this.strokeWidth = strokeWidth;
            return this;
        }

        public Builder dashed(Boolean dashed) {
            this.dashed = dashed;
            return this;
        }

        public Builder arrowHead(String arrowHead) {
            this.arrowHead = arrowHead;
            return this;
        }

        public Builder routing(String routing) {
            this.routing = routing;
            return this;
        }

        public Builder animated(Boolean animated) {
            this.animated = animated;
            return this;
        }

        public Builder extra(String key, Object value) {
            if (key != null) {
                this.extra.put(key, value);
            }
            return this;
        }

        public Builder extra(Map<String, ?> map) {
            if (map != null) {
                this.extra.putAll(map);
            }
            return this;
        }

        public EdgeStyle build() {
            return new EdgeStyle(this);
        }
    }
}
