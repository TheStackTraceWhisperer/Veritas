package grrrrreat.dsl;

import groovy.lang.Script;
import grrrrreat.GrrrrreatEngine;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Vocabulary;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Groovy {@link Script} base class for driver scripts that link model and visualization files
 * and emit HTML/CSS/JS diagram outputs.
 */
public abstract class DriverScript extends Script {

    protected DriverDsl.ExecutionContext getCtx() {
        return (DriverDsl.ExecutionContext) getBinding().getVariable(DriverDsl.CONTEXT_BINDING_KEY);
    }

    public GrrrrreatEngine getEngine() {
        return getCtx().engine;
    }

    public Vocabulary loadVocabulary(String path) {
        return getCtx().engine.loadVocabulary(getCtx().resolveInput(path));
    }

    public Model loadModel(String path) {
        return getCtx().engine.loadModel(getCtx().resolveInput(path));
    }

    public ViewSet loadViews(String path, Model model) {
        return getCtx().engine.loadViews(getCtx().resolveInput(path), model);
    }

    public String render(ResolvedView view) {
        return getCtx().engine.renderHtml(view);
    }

    public Path render(ResolvedView view, String outputPath) {
        String html = getCtx().engine.renderHtml(view);
        return writeOutput(outputPath, html);
    }

    public Path render(ViewSet views, String viewKey, String outputPath) {
        return render(views.get(viewKey), outputPath);
    }

    public Path renderAll(ViewSet views, String outputPath) {
        String html = getCtx().engine.renderHtml(views);
        return writeOutput(outputPath, html);
    }

    public Path renderHtml(ViewSet views, String outputPath) {
        return renderAll(views, outputPath);
    }

    private Path writeOutput(String outputPath, String content) {
        Path out = getCtx().resolveOutput(outputPath);
        try {
            if (out.getParent() != null) {
                Files.createDirectories(out.getParent());
            }
            Files.writeString(out, content);
            getCtx().writtenFiles.add(out);
            return out;
        } catch (IOException e) {
            throw new ModelDslException("Failed writing HTML output to " + out, e);
        }
    }
}
