package veritas.cli;

import veritas.cli.command.CommandRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VeritasCliTest {

    private static Path examplesDirectory() {
        Path direct = Path.of("examples");
        return Files.isDirectory(direct) ? direct : Path.of("..", "examples");
    }

    private static ExecutionResult runCli(String... arguments) {
        ByteArrayOutputStream outputBuffer = new ByteArrayOutputStream();
        ByteArrayOutputStream errorBuffer = new ByteArrayOutputStream();
        int exitCode = new CommandRunner(
                new PrintStream(outputBuffer, true, StandardCharsets.UTF_8),
                new PrintStream(errorBuffer, true, StandardCharsets.UTF_8)
        ).run(arguments);
        return new ExecutionResult(
                exitCode,
                outputBuffer.toString(StandardCharsets.UTF_8),
                errorBuffer.toString(StandardCharsets.UTF_8)
        );
    }

    @Test
    void validatesExampleWorkspaces() {
        Path examples = examplesDirectory();
        ExecutionResult result = runCli(
                "validate",
                examples.resolve("commerce/views.vrt").toString(),
                examples.resolve("orders-flow/orders.vrt").toString(),
                examples.resolve("layout-showcase/showcase.vrt").toString()
        );
        assertEquals(0, result.exitCode(), "stderr: " + result.errorText());
        assertTrue(result.outputText().contains("OK "));
    }

    @Test
    void rendersMultiViewHtmlFromImportedGrrWorkspace(@TempDir Path tempDirectory) throws Exception {
        Path examples = examplesDirectory();
        Path outputFile = tempDirectory.resolve("commerce.html");

        ExecutionResult result = runCli(
                "render",
                examples.resolve("commerce/views.vrt").toString(),
                "--out",
                outputFile.toString()
        );
        assertEquals(0, result.exitCode(), "stderr: " + result.errorText());
        assertTrue(Files.isRegularFile(outputFile));

        String html = Files.readString(outputFile);
        assertTrue(html.contains("<!DOCTYPE html>"));
        assertTrue(html.contains("\"landscape\""));
        assertTrue(html.contains("\"commerce-detail\""));
        assertTrue(html.contains("\"orders-internals\""));
        assertTrue(html.contains("\"model-definition\""));
        assertTrue(html.contains("#f8fafc"));
        assertTrue(html.contains("fontawesome-free"));
        assertTrue(html.contains("\"icon\":\"fa-solid fa-database\""));
    }

    @Test
    void rendersLayoutShowcaseWithAllBuiltInViewersAndElkAlgorithms(@TempDir Path tempDirectory) throws Exception {
        Path examples = examplesDirectory();
        Path outputFile = tempDirectory.resolve("showcase.html");

        ExecutionResult result = runCli(
                "render",
                examples.resolve("layout-showcase/showcase.vrt").toString(),
                "--out",
                outputFile.toString()
        );
        assertEquals(0, result.exitCode(), "stderr: " + result.errorText());
        String html = Files.readString(outputFile);
        assertTrue(html.contains("d3.min.js"));
        assertTrue(html.contains("cytoscape.min.js"));
        assertTrue(html.contains("three.min.js"));
        assertTrue(html.contains("3d-force-graph.min.js"));
        assertTrue(html.contains("\"tech\":\"Kafka\""));
        assertTrue(html.contains("\"algorithm\":\"radial\""));
        assertTrue(html.contains("\"edgeRouting\":\"splines\""));
    }

    @Test
    void rendersSingleViewFromSeparateModelAndViewsFiles(@TempDir Path tempDirectory) throws Exception {
        Path examples = examplesDirectory();
        Path outputFile = tempDirectory.resolve("landscape.html");

        ExecutionResult result = runCli(
                "render",
                examples.resolve("commerce/model.vrt").toString(),
                "--views",
                examples.resolve("commerce/views.vrt").toString(),
                "--view",
                "landscape",
                "--out",
                outputFile.toString()
        );
        assertEquals(0, result.exitCode(), "stderr: " + result.errorText());
        String html = Files.readString(outputFile);
        assertTrue(html.contains("\"landscape\""));
        assertFalse(html.contains("\"orders-internals\""));
    }

    @Test
    void failsValidationAndPrintsQuickFixHintsOnBrokenFile(@TempDir Path tempDirectory) throws Exception {
        Path brokenFile = tempDirectory.resolve("broken.vrt");
        Files.writeString(brokenFile, """
                model "Broken" {
                    vocabulary v { kind service }
                    servcie api "API"
                }
                """);

        ExecutionResult result = runCli("validate", brokenFile.toString());
        assertEquals(1, result.exitCode());
        assertTrue(result.errorText().contains("UNKNOWN_ELEMENT_KIND"));
        assertTrue(result.errorText().contains("Did you mean 'service'?"));
        assertTrue(result.errorText().contains("hint: Replace 'servcie' with 'service'"));
    }

    private record ExecutionResult(int exitCode, String outputText, String errorText) {
    }
}
