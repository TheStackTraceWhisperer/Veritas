package grrrrreat.extension;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Extension point for customizing the visualization DSL with custom macros and view transforms.
 */
public interface ViewExtension {

    String name();

    /**
     * Custom DSL verbs callable inside {@code views { ... }} and {@code view { ... }} blocks.
     * Receives {@code (currentBuilder, argsArray)} and returns an optional result.
     */
    default Map<String, BiFunction<Object, Object[], Object>> viewMacros() {
        return Map.of();
    }

    default List<ViewTransform> transforms() {
        return List.of();
    }
}
