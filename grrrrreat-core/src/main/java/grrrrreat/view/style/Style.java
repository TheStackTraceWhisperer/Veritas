package grrrrreat.view.style;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Visual style properties for a node or cluster in a {@link grrrrreat.view.ResolvedView}.
 * Null fields mean "unset" and are inherited during style cascading.
 */
public final class Style {

    public static final Style EMPTY = builder().build();

    private final String shape;
    private final String fill;
    private final String stroke;
    private final String color;
    private final Double strokeWidth;
    private final Boolean dashed;
    private final String badge;
    private final String icon;
    private final Integer fontSize;
    private final Map<String, Object> extra;

    private Style(Builder builder) {
        this.shape = builder.shape;
        this.fill = builder.fill;
        this.stroke = builder.stroke;
        this.color = builder.color;
        this.strokeWidth = builder.strokeWidth;
        this.dashed = builder.dashed;
        this.badge = builder.badge;
        this.icon = builder.icon;
        this.fontSize = builder.fontSize;
        this.extra = Collections.unmodifiableMap(new LinkedHashMap<>(builder.extra));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String shape() {
        return shape;
    }

    public String fill() {
        return fill;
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

    public String badge() {
        return badge;
    }

    public String icon() {
        return icon;
    }

    public Integer fontSize() {
        return fontSize;
    }

    public Map<String, Object> extra() {
        return extra;
    }

    public Style merge(Style override) {
        if (override == null) {
            return this;
        }
        Builder builder = new Builder();
        builder.shape = override.shape != null ? override.shape : this.shape;
        builder.fill = override.fill != null ? override.fill : this.fill;
        builder.stroke = override.stroke != null ? override.stroke : this.stroke;
        builder.color = override.color != null ? override.color : this.color;
        builder.strokeWidth = override.strokeWidth != null ? override.strokeWidth : this.strokeWidth;
        builder.dashed = override.dashed != null ? override.dashed : this.dashed;
        builder.badge = override.badge != null ? override.badge : this.badge;
        builder.icon = override.icon != null ? override.icon : this.icon;
        builder.fontSize = override.fontSize != null ? override.fontSize : this.fontSize;
        builder.extra.putAll(this.extra);
        builder.extra.putAll(override.extra);
        return builder.build();
    }

    public static final class Builder {
        private String shape;
        private String fill;
        private String stroke;
        private String color;
        private Double strokeWidth;
        private Boolean dashed;
        private String badge;
        private String icon;
        private Integer fontSize;
        private final Map<String, Object> extra = new LinkedHashMap<>();

        public Builder shape(String shape) {
            this.shape = shape;
            return this;
        }

        public Builder fill(String fill) {
            this.fill = fill;
            return this;
        }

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

        public Builder badge(String badge) {
            this.badge = badge;
            return this;
        }

        public Builder icon(String icon) {
            this.icon = icon;
            return this;
        }

        public Builder fontSize(Integer fontSize) {
            this.fontSize = fontSize;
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

        public Style build() {
            return new Style(this);
        }
    }
}
