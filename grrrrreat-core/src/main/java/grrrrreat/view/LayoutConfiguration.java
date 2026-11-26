package grrrrreat.view;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Layout configuration hints consumed by browser graph viewers.
 */
public final class LayoutConfiguration {

    public enum Direction {
        TB, LR, BT, RL;

        public static Direction parse(String value) {
            if (value == null || value.isBlank()) {
                return TB;
            }
            return switch (value.trim().toUpperCase()) {
                case "TB", "TD" -> TB;
                case "LR" -> LR;
                case "BT" -> BT;
                case "RL" -> RL;
                default -> throw new IllegalArgumentException("Unsupported layout direction: '" + value + "'");
            };
        }
    }

    public static final LayoutConfiguration DEFAULT = builder().build();

    private final Direction direction;
    private final int rankSpacing;
    private final int nodeSpacing;
    private final int clusterPadding;
    private final Map<String, Object> hints;

    private LayoutConfiguration(Builder builder) {
        this.direction = Objects.requireNonNull(builder.direction);
        this.rankSpacing = builder.rankSpacing;
        this.nodeSpacing = builder.nodeSpacing;
        this.clusterPadding = builder.clusterPadding;
        this.hints = Collections.unmodifiableMap(new LinkedHashMap<>(builder.hints));
    }

    public static Builder builder() {
        return new Builder();
    }

    public Direction direction() {
        return direction;
    }

    public int rankSpacing() {
        return rankSpacing;
    }

    public int nodeSpacing() {
        return nodeSpacing;
    }

    public int clusterPadding() {
        return clusterPadding;
    }

    public Map<String, Object> hints() {
        return hints;
    }

    public static final class Builder {
        private Direction direction = Direction.TB;
        private int rankSpacing = 72;
        private int nodeSpacing = 44;
        private int clusterPadding = 24;
        private final Map<String, Object> hints = new LinkedHashMap<>();

        public Builder direction(Direction direction) {
            if (direction != null) {
                this.direction = direction;
            }
            return this;
        }

        public Builder rankSpacing(int rankSpacing) {
            if (rankSpacing > 0) {
                this.rankSpacing = rankSpacing;
            }
            return this;
        }

        public Builder nodeSpacing(int nodeSpacing) {
            if (nodeSpacing > 0) {
                this.nodeSpacing = nodeSpacing;
            }
            return this;
        }

        public Builder clusterPadding(int clusterPadding) {
            if (clusterPadding >= 0) {
                this.clusterPadding = clusterPadding;
            }
            return this;
        }

        public Builder hint(String key, Object value) {
            if (key != null) {
                this.hints.put(key, value);
            }
            return this;
        }

        public Builder hints(Map<String, ?> map) {
            if (map != null) {
                this.hints.putAll(map);
            }
            return this;
        }

        public LayoutConfiguration build() {
            return new LayoutConfiguration(this);
        }
    }
}
