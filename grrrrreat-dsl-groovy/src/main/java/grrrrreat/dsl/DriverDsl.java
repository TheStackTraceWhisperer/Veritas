package grrrrreat.dsl;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import grrrrreat.GrrrrreatEngine;
import grrrrreat.model.ModelDslException;
import org.codehaus.groovy.control.CompilerConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java runtime that executes Groovy driver scripts linking a model, views, and rendered outputs.
 */
public final class DriverDsl {

    static final String CONTEXT_BINDING_KEY = "__grrrrreat_driver_ctx__";

    private DriverDsl() {
    }

    public record DriverResult(Object value, List<Path> writtenFiles) {
        public DriverResult {
            writtenFiles = List.copyOf(writtenFiles == null ? List.of() : writtenFiles);
        }
    }

    public static final class ExecutionContext {
        final GrrrrreatEngine engine;
        final Path inputBaseDir;
        final Path outputBaseDir;
        final List<Path> writtenFiles = new ArrayList<>();
        final GroovyShell shell;

        ExecutionContext(GrrrrreatEngine engine, Path inputBaseDir, Path outputBaseDir) {
            this.engine = Objects.requireNonNull(engine, "engine must not be null");
            this.inputBaseDir = inputBaseDir;
            this.outputBaseDir = outputBaseDir != null ? outputBaseDir : inputBaseDir;

            Binding binding = new Binding();
            binding.setVariable("engine", engine);
            binding.setVariable(CONTEXT_BINDING_KEY, this);
            CompilerConfiguration config = new CompilerConfiguration();
            config.setScriptBaseClass(DriverScript.class.getName());
            this.shell = new GroovyShell(DriverDsl.class.getClassLoader(), binding, config);
        }

        Path resolveInput(String pathStr) {
            Path p = Path.of(pathStr);
            if (p.isAbsolute() || inputBaseDir == null) {
                return p.normalize();
            }
            return inputBaseDir.resolve(p).normalize();
        }

        Path resolveOutput(String pathStr) {
            Path p = Path.of(pathStr);
            if (p.isAbsolute() || outputBaseDir == null) {
                return p.normalize();
            }
            return outputBaseDir.resolve(p).normalize();
        }
    }

    public static DriverResult run(GrrrrreatEngine engine, Path scriptPath, Path outputBaseDir) {
        Path abs = scriptPath.toAbsolutePath().normalize();
        if (!Files.exists(abs)) {
            throw new ModelDslException("Driver script not found: " + abs);
        }
        try {
            ExecutionContext ctx = new ExecutionContext(engine, abs.getParent(), outputBaseDir);
            Object val = ctx.shell.evaluate(Files.readString(abs), abs.getFileName().toString());
            return new DriverResult(val, ctx.writtenFiles);
        } catch (IOException e) {
            throw new ModelDslException("Failed reading driver script: " + abs, e);
        }
    }

    public static DriverResult run(GrrrrreatEngine engine, String source, Path inputBaseDir, Path outputBaseDir) {
        ExecutionContext ctx = new ExecutionContext(engine, inputBaseDir, outputBaseDir);
        Object val = ctx.shell.evaluate(source, "driver.groovy");
        return new DriverResult(val, ctx.writtenFiles);
    }
}
