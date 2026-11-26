package grrrrreat;

import grrrrreat.dsl.DriverDsl;
import grrrrreat.render.ElkGraphViewer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DriverScriptTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    @Test
    void executesCommerceAndDataPipelineDriverScripts(@TempDir Path tmp) throws IOException {
        Path commerceOut = tmp.resolve("commerce");
        DriverDsl.DriverResult commerceRes = engine.runDriver(
                TestPaths.repoPath("examples/commerce/render.groovy"),
                commerceOut
        );
        assertEquals(2, commerceRes.writtenFiles().size());
        String landscape = Files.readString(commerceOut.resolve("landscape.html"));
        assertTrue(landscape.contains("<!DOCTYPE html>"));
        assertTrue(landscape.contains(ElkGraphViewer.CDN_URL));
        String commerceIndex = Files.readString(commerceOut.resolve("index.html"));
        assertTrue(commerceIndex.contains("VIEW_DATA"));
        assertTrue(commerceIndex.contains("commerce-detail"));

        Path pipelineOut = tmp.resolve("data-pipeline");
        DriverDsl.DriverResult pipelineRes = engine.runDriver(
                TestPaths.repoPath("examples/data-pipeline/render.groovy"),
                pipelineOut
        );
        assertEquals(2, pipelineRes.writtenFiles().size());
        assertTrue(Files.readString(pipelineOut.resolve("end-to-end.html")).contains("<!DOCTYPE html>"));
        assertTrue(Files.readString(pipelineOut.resolve("index.html")).contains("VIEW_DATA"));
    }

    @Test
    void runsInlineDriverScriptLinkingSeparateModelAndViewFiles(@TempDir Path tmp) throws IOException {
        Files.writeString(tmp.resolve("arch-model.groovy"), """
                model('Inline Link') {
                    vocabulary('v') {
                        elementKind('node')
                        relationKind('calls')
                    }
                    def a = node('a', 'Alpha')
                    def b = node('b', 'Beta')
                    a.calls(b, 'Ping')
                }
                """);
        Files.writeString(tmp.resolve("arch-views.groovy"), """
                views {
                    view('main') {
                        includeAll()
                    }
                }
                """);

        DriverDsl.DriverResult res = engine.runDriver("""
                def m = loadModel('arch-model.groovy')
                def v = loadViews('arch-views.groovy', m)
                render(v, 'main', 'out/main.html')
                """, tmp, tmp);

        Path htmlPath = tmp.resolve("out/main.html");
        assertEquals(1, res.writtenFiles().size());
        assertTrue(Files.exists(htmlPath));
        String content = Files.readString(htmlPath);
        assertTrue(content.contains("Alpha"));
        assertTrue(content.contains("Beta"));
        assertTrue(content.contains(ElkGraphViewer.CDN_URL));
    }
}
