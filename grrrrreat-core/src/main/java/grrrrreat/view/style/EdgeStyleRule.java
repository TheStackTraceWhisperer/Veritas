package grrrrreat.view.style;

import grrrrreat.model.Relationship;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Matches model {@link Relationship}s and applies an {@link EdgeStyle} at a given specificity.
 */
public record EdgeStyleRule(
        int specificity,
        Predicate<Relationship> matcher,
        EdgeStyle style
) {
    public EdgeStyleRule {
        Objects.requireNonNull(matcher, "matcher must not be null");
        Objects.requireNonNull(style, "style must not be null");
    }
}
