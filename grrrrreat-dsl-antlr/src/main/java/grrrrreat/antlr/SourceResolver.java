package grrrrreat.antlr;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Resolves {@code import "..."} paths for the ANTLR compiler (from disk or an in-memory LSP buffer overlay).
 */
@FunctionalInterface
public interface SourceResolver {

    record ResolvedSource(String sourceName, String content, Path baseDirectory) {
    }

    Optional<ResolvedSource> resolve(String importPath, String fromSourceName);

    static SourceResolver fileSystem(Path defaultBaseDirectory) {
        return (importPath, fromSourceName) -> {
            Path base = resolveBaseDirectory(fromSourceName, defaultBaseDirectory);
            Path candidate = Path.of(importPath);
            Path resolved = (candidate.isAbsolute() || base == null)
                    ? candidate.normalize()
                    : base.resolve(candidate).normalize();
            if (!Files.isRegularFile(resolved)) {
                return Optional.empty();
            }
            try {
                return Optional.of(new ResolvedSource(
                        resolved.toAbsolutePath().normalize().toString(),
                        Files.readString(resolved),
                        resolved.toAbsolutePath().normalize().getParent()
                ));
            } catch (IOException exception) {
                return Optional.empty();
            }
        };
    }

    static SourceResolver empty() {
        return (importPath, fromSourceName) -> Optional.empty();
    }

    private static Path resolveBaseDirectory(String fromSourceName, Path defaultBaseDirectory) {
        if (fromSourceName != null && !fromSourceName.isBlank()) {
            try {
                if (fromSourceName.startsWith("file:")) {
                    return Path.of(java.net.URI.create(fromSourceName)).toAbsolutePath().normalize().getParent();
                }
                Path path = Path.of(fromSourceName);
                if (path.isAbsolute() || path.getParent() != null) {
                    return path.toAbsolutePath().normalize().getParent();
                }
            } catch (Exception ignored) {
            }
        }
        return defaultBaseDirectory;
    }
}
