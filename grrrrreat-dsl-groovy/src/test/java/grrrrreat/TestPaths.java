package grrrrreat;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves repository-relative paths consistently whether tests run from the reactor root,
 * the {@code grrrrreat-dsl-groovy} module directory, or an IDE test runner.
 */
final class TestPaths {

    private TestPaths() {
    }

    static Path repoPath(String relative) {
        Path direct = Path.of(relative);
        if (Files.exists(direct)) {
            return direct;
        }
        Path fromParent = Path.of("..").resolve(relative).normalize();
        if (Files.exists(fromParent)) {
            return fromParent;
        }
        return direct;
    }
}
