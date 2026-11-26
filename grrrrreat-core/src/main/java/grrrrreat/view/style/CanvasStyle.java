package grrrrreat.view.style;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Canvas-level styling for a {@link grrrrreat.view.ResolvedView}.
 */
public final class CanvasStyle {

    public static final CanvasStyle DEFAULT = builder()
            .background("#ffffff")
            .font("Inter, system-ui, -apple-system, sans-serif")
            .build();

    private final String background;
    private final String font;
    private final Map<String, Object> extra;

    private CanvasStyle(Builder builder) {
        this.background = builder.background;
        this.font = builder.font;
        this.extra = Collections.unmodifiableMap(new LinkedHashMap<>(builder.extra));
    }

    public static Builder builder() {
        return new Builder();
    }

    public String background() {
        return background;
    }

    public String font() {
        return font;
    }

    public Map<String, Object> extra() {
        return extra;
    }

    public CanvasStyle merge(CanvasStyle override) {
        if (override == null) {
            return this;
        }
        Builder builder = new Builder();
        builder.background = override.background != null ? override.background : this.background;
        builder.font = override.font != null ? override.font : this.font;
        builder.extra.putAll(this.extra);
        builder.extra.putAll(override.extra);
        return builder.build();
    }

    public static final class Builder {
        private String background;
        private String font;
        private final Map<String, Object> extra = new LinkedHashMap<>();

        public Builder background(String background) {
            this.background = background;
            return this;
        }

        public Builder font(String font) {
            this.font = font;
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

        public CanvasStyle build() {
            return new CanvasStyle(this);
        }
    }
}
