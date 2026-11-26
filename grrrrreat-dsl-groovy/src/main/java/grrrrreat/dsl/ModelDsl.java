package grrrrreat.dsl;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import grrrrreat.ext.ModelExtension;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Vocabulary;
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
import java.util.function.BiFunction;

/**
 * Pure Java runtime that compiles and evaluates Groovy model and vocabulary DSL scripts.
 */
public final class ModelDsl {

    static final String CONTEXT_BINDING_KEY = "__grrrrreat_model_ctx__";

    private ModelDsl() {
    }

    public static final class ExecutionContext {
        Path baseDir;
        final List<ModelExtension> extensions = new ArrayList<>();
        final Map<String, Vocabulary> vocabularies = new LinkedHashMap<>();
        final Map<String, BiFunction<Object, Object[], Object>> macros = new LinkedHashMap<>();
        final Deque<ModelBuilder> activeModelBuilders = new ArrayDeque<>();
        Model lastModel;
        Vocabulary lastVocabulary;
        final GroovyShell shell;

        ExecutionContext(Path baseDir, List<ModelExtension> extensions) {
            this.baseDir = baseDir;
            if (extensions != null) {
                this.extensions.addAll(extensions);
                for (ModelExtension ext : extensions) {
                    if (ext.vocabulary() != null) {
                        vocabularies.put(ext.vocabulary().name(), ext.vocabulary());
                    }
                    if (ext.modelMacros() != null) {
                        macros.putAll(ext.modelMacros());
                    }
                }
            }
            Binding binding = new Binding();
            binding.setVariable(CONTEXT_BINDING_KEY, this);
            CompilerConfiguration config = new CompilerConfiguration();
            config.setScriptBaseClass(ModelScript.class.getName());
            this.shell = new GroovyShell(ModelDsl.class.getClassLoader(), binding, config);
        }

        Object evalFile(String pathStr) {
            Path resolved = resolvePath(pathStr);
            if (!Files.exists(resolved)) {
                throw new ModelDslException("Included model/vocabulary file not found: " + resolved);
            }
            Path prevDir = baseDir;
            baseDir = resolved.getParent();
            try {
                return shell.evaluate(Files.readString(resolved), resolved.getFileName().toString());
            } catch (IOException e) {
                throw new ModelDslException("Failed reading included file: " + resolved, e);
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

    public static Model loadModel(Path path) {
        return loadModel(path, List.of());
    }

    public static Model loadModel(Path path, List<ModelExtension> extensions) {
        Path abs = path.toAbsolutePath().normalize();
        if (!Files.exists(abs)) {
            throw new ModelDslException("Model file not found: " + abs);
        }
        try {
            ExecutionContext ctx = new ExecutionContext(abs.getParent(), extensions);
            Object result = ctx.shell.evaluate(Files.readString(abs), abs.getFileName().toString());
            return extractModel(ctx, result);
        } catch (IOException e) {
            throw new ModelDslException("Failed reading model file: " + abs, e);
        }
    }

    public static Model loadModel(String source, Path baseDir, List<ModelExtension> extensions) {
        ExecutionContext ctx = new ExecutionContext(baseDir, extensions);
        Object result = ctx.shell.evaluate(source, "model.groovy");
        return extractModel(ctx, result);
    }

    public static Vocabulary loadVocabulary(Path path) {
        return loadVocabulary(path, List.of());
    }

    public static Vocabulary loadVocabulary(Path path, List<ModelExtension> extensions) {
        Path abs = path.toAbsolutePath().normalize();
        if (!Files.exists(abs)) {
            throw new ModelDslException("Vocabulary file not found: " + abs);
        }
        try {
            ExecutionContext ctx = new ExecutionContext(abs.getParent(), extensions);
            Object result = ctx.shell.evaluate(Files.readString(abs), abs.getFileName().toString());
            return extractVocabulary(ctx, result);
        } catch (IOException e) {
            throw new ModelDslException("Failed reading vocabulary file: " + abs, e);
        }
    }

    public static Vocabulary loadVocabulary(String source, Path baseDir, List<ModelExtension> extensions) {
        ExecutionContext ctx = new ExecutionContext(baseDir, extensions);
        Object result = ctx.shell.evaluate(source, "vocabulary.groovy");
        return extractVocabulary(ctx, result);
    }

    private static Model extractModel(ExecutionContext ctx, Object result) {
        if (result instanceof Model m) {
            return m;
        }
        if (ctx.lastModel != null) {
            return ctx.lastModel;
        }
        throw new ModelDslException("Model script did not produce a Model via model(\"...\") { ... }");
    }

    private static Vocabulary extractVocabulary(ExecutionContext ctx, Object result) {
        if (result instanceof Vocabulary v) {
            return v;
        }
        if (ctx.lastVocabulary != null) {
            return ctx.lastVocabulary;
        }
        throw new ModelDslException("Vocabulary script did not produce a Vocabulary via vocabulary(\"...\") { ... }");
    }
}
