package grrrrreat.view;

import grrrrreat.model.Element;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Declarative element-selection steps evaluated sequentially when projecting a {@link ViewSpecification}.
 */
public sealed interface SelectionStep permits
        SelectionStep.IncludeAll,
        SelectionStep.IncludePredicate,
        SelectionStep.ExcludePredicate,
        SelectionStep.Scope,
        SelectionStep.IncludeNeighbors {

    record IncludeAll() implements SelectionStep {}

    record IncludePredicate(Predicate<Element> predicate) implements SelectionStep {
        public IncludePredicate {
            Objects.requireNonNull(predicate);
        }
    }

    record ExcludePredicate(Predicate<Element> predicate) implements SelectionStep {
        public ExcludePredicate {
            Objects.requireNonNull(predicate);
        }
    }

    record Scope(String elementId, int depth) implements SelectionStep {
        public Scope {
            Objects.requireNonNull(elementId);
        }
    }

    record IncludeNeighbors(int depth) implements SelectionStep {}
}
