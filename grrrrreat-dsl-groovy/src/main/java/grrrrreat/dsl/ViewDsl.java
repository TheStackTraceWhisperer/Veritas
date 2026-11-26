package grrrrreat.dsl;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import grrrrreat.ext.ViewExtension;
import grrrrreat.ext.ViewTransform;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.view.ViewSet;
import org.codehaus.groovy.control.CompilerConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Pure Java runtime that compiles and evaluates Groovy visualization DSL scripts against a {@link Model}.
 */
public final class ViewDsl {

    static final String CONTEXT_BINDING_KEY = "__grrrrreat_view_ctx__";

    private ViewDsl() {
    }

    public static final class ExecutionContext {
        Path baseDir;
        final Model model;
        final List<ViewExtension> extensions = new ArrayList<>();
        final List<ViewTransform> globalTransforms = new ArrayList<>();
        final Map<String, BiFunction<Object, Object[], Object>> macros = new LinkedHashMap<>();
        final Deque<ViewsBuilder> activeViewsBuilders = new ArrayDeque<>();
        ViewSet lastViewSet;
        final GroovyShell shell;

        ExecutionContext(
                Path baseDir,
                Model model,
                List<ViewExtension> extensions,
                List<ViewTransform> globalTransforms
        ) {
            this.baseDir = baseDir;
            this.model = Objects.requireNonNull(model, "model must not be null");
            if (extensions != null) {
                this.extensions.addAll(extensions);
                for (ViewExtension ext : extensions) {
                    if (ext.viewMacros() != null) {
                        macros.putAll(ext.viewMacros());
                    }
                    if (ext.transforms() != null) {
                        this.globalTransforms.addAll(ext.transforms());
                    }
                }
            }
            if (globalTransforms != null) {
                this.globalTransforms.addAll(globalTransforms);
            }
            Binding binding = new Binding();
            binding.setVariable("model", model);
            binding.setVariable(CONTEXT_BINDING_KEY, this);
            CompilerConfiguration config = new CompilerConfiguration();
            config.setScriptBaseClass(ViewsScript.class.getName());
            this.shell = new GroovyShell(ViewDsl.class.getClassLoader(), binding, config);
        }

        Object evalFile(String pathStr) {
            Path resolved = resolvePath(pathStr);
            if (!Files.exists(resolved)) {
                throw new ModelDslException("Included views file not found: " + resolved);
            }
            Path prevDir = baseDir;
            baseDir = resolved.getParent();
            try {
                return shell.evaluate(Files.readString(resolved), resolved.getFileName().toString());
            } catch (IOException e) {
                throw new ModelDslException("Failed reading included views file: " + resolved, e);
            } finally {
                baseDir = prevDir;
            }
        }

        Path resolvePath(String pathStr) {
            Path p = Path.of(pathStr);
            if (p.isAbsolute() || baseDir == null) {
                return p.normalize();
            }
            return baseDir.resolve(p).normalize();
        }
    }

    public static ViewSet loadViews(Path path, Model model) {
        return loadViews(path, model, List.of(), List.of());
    }

    public static ViewSet loadViews(
            Path path,
            Model model,
            List<ViewExtension> extensions,
            List<ViewTransform> globalTransforms
    ) {
        Path abs = path.toAbsolutePath().normalize();
        if (!Files.exists(abs)) {
            throw new ModelDslException("Views file not found: " + abs);
        }
        try {
            ExecutionContext ctx = new ExecutionContext(abs.getParent(), model, extensions, globalTransforms);
            Object result = ctx.shell.evaluate(Files.readString(abs), abs.getFileName().toString());
            return extractViewSet(ctx, result);
        } catch (IOException e) {
            throw new ModelDslException("Failed reading views file: " + abs, e);
        }
    }

    public static ViewSet loadViews(
            String source,
            Model model,
            Path baseDir,
            List<ViewExtension> extensions,
            List<ViewTransform> globalTransforms
    ) {
        ExecutionContext ctx = new ExecutionContext(baseDir, model, extensions, globalTransforms);
        Object result = ctx.shell.evaluate(source, "views.groovy");
        return extractViewSet(ctx, result);
    }

    private static ViewSet extractViewSet(ExecutionContext ctx, Object result) {
        if (result instanceof ViewSet vs) {
            return vs;
        }
        if (ctx.lastViewSet != null) {
            return ctx.lastViewSet;
        }
        throw new ModelDslException("Views script did not produce a ViewSet via views { ... }");
    }
}
