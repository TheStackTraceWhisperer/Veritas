package grrrrreat.view;

import lombok.Singular;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Layout configuration hints consumed by browser graph viewers.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record LayoutConfiguration(
        Direction direction,
        int rankSpacing,
        int nodeSpacing,
        int clusterPadding,
        @Singular Map<String, Object> hints
) {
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

    public LayoutConfiguration {
        direction = direction == null ? Direction.TB : direction;
        rankSpacing = rankSpacing > 0 ? rankSpacing : 72;
        nodeSpacing = nodeSpacing > 0 ? nodeSpacing : 44;
        clusterPadding = clusterPadding >= 0 ? clusterPadding : 24;
        hints = Collections.unmodifiableMap(new LinkedHashMap<>(hints == null ? Map.of() : hints));
    }

    public static class Builder {
        private Direction direction = Direction.TB;
        private int rankSpacing = 72;
        private int nodeSpacing = 44;
        private int clusterPadding = 24;
    }
}
