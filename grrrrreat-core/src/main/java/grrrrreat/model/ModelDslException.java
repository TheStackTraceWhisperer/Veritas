package grrrrreat.model;

/**
 * Unchecked exception thrown when parsing, building, or validating a model or view DSL script fails.
 */
public class ModelDslException extends RuntimeException {

    public ModelDslException(String message) {
        super(message);
    }

    public ModelDslException(String message, Throwable cause) {
        super(message, cause);
    }
}
