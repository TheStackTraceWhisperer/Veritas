package grrrrreat.render;

import grrrrreat.model.ModelDslException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Loads static HTML/CSS/JS viewer templates from classpath resources.
 */
public final class ResourceLoader {

    private ResourceLoader() {
    }

    public static String loadUtf8(String resourcePath) {
        try (InputStream inputStream = ResourceLoader.class.getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new ModelDslException("Missing classpath resource: " + resourcePath);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new ModelDslException("Failed reading classpath resource: " + resourcePath, exception);
        }
    }
}
