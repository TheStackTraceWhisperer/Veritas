package grrrrreat.extension;

import grrrrreat.model.Model;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.Vocabulary;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Extension point for customizing the modeling DSL, contributing reusable vocabularies,
 * registering custom DSL verbs/macros, adding model-level validators, and post-processing models.
 */
public interface ModelExtension {

    String name();

    default Vocabulary vocabulary() {
        return null;
    }

    /**
     * Custom DSL verbs callable inside {@code model { ... }} and element closures.
     * Receives {@code (currentBuilder, argsArray)} and returns an optional result.
     */
    default Map<String, BiFunction<Object, Object[], Object>> modelMacros() {
        return Map.of();
    }

    default List<Function<Model, List<ValidationIssue>>> validators() {
        return List.of();
    }

    default Consumer<Model> postProcessor() {
        return model -> {};
    }
}
