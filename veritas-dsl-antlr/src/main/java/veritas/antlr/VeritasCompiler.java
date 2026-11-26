package veritas.antlr;

import veritas.antlr.compiler.CompilationPipeline;
import veritas.model.Model;
import veritas.render.HtmlRenderer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Fault-tolerant ANTLR4 compiler facade for keyword-free {@code .vrt} files.
 * Delegates compilation to {@link CompilationPipeline} and returns a {@link DocumentAnalysis}
 * even when syntax or semantic errors are present.
 */
public final class VeritasCompiler {

    private final CompilationPipeline pipeline;

    public VeritasCompiler() {
        this(HtmlRenderer.defaultViewers().keySet());
    }

    public VeritasCompiler(Set<String> registeredViewers) {
        this.pipeline = new CompilationPipeline(registeredViewers);
    }

    public DocumentAnalysis compileModel(Path path) throws IOException {
        Path absolutePath = path.toAbsolutePath().normalize();
        return analyze(
                Files.readString(absolutePath),
                absolutePath.toString(),
                SourceResolver.fileSystem(absolutePath.getParent())
        );
    }

    public DocumentAnalysis compileViews(Path path, Model externalModel) throws IOException {
        Path absolutePath = path.toAbsolutePath().normalize();
        return analyze(
                Files.readString(absolutePath),
                absolutePath.toString(),
                SourceResolver.fileSystem(absolutePath.getParent()),
                externalModel
        );
    }

    public DocumentAnalysis analyze(String source, String sourceName, SourceResolver resolver) {
        return analyze(source, sourceName, resolver, null);
    }

    public DocumentAnalysis analyze(String source, String sourceName, SourceResolver resolver, Model externalModel) {
        return pipeline.analyze(source, sourceName, resolver, externalModel);
    }
}
