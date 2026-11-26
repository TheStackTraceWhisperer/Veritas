package grrrrreat.view.style;

import grrrrreat.model.Element;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Matches model {@link Element}s and applies a {@link Style} at a given specificity.
 */
public record StyleRule(
        int specificity,
        Predicate<Element> matcher,
        Style style
) {
    public StyleRule {
        Objects.requireNonNull(matcher, "matcher must not be null");
        Objects.requireNonNull(style, "style must not be null");
    }
}
