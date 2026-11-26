package grrrrreat.antlr;

import grrrrreat.model.Model;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GrrrrreatViewsAndHtmlTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    @Test
    void compilesSeparateModelAndViewsFilesAndRendersHtml(@TempDir Path tempDirectory) throws IOException {
        Path modelPath = tempDirectory.resolve("model.grr");
        Files.writeString(modelPath, """
                model "Platform" {
                    vocabulary v {
                        kind system
                        kind class
                        kind table
                        relation calls [control-flow]
                        relation implements [structure, back-flow]
                        relation writes [data-flow]
                    }

                    system orders "Orders System" {
                        class svc "OrderService.java" [core]
                        class impl "OrderImpl.java"
                        table tbl "orders"
                        svc -> tbl : writes "Order row"
                        impl -> svc : implements
                    }
                    system billing "Billing System" {
                        class pay "PaymentClient.java"
                    }
                    svc -> pay : calls "authorize()"
                }
                """);

        Path viewsPath = tempDirectory.resolve("views.grr");
        Files.writeString(viewsPath, """
                views {
                    styles {
                        node kind=system { fill = "#f1f5f9"; dashed = true }
                        node kind=class { shape = "box"; fill = "#e0f2fe"; stroke = "#0284c7" }
                        edge tag=back-flow { layout = "reverse"; arrowHead = "hollow" }
                        edge tag=data-flow { stroke = "#0d9488"; dashed = true; animated = true }
                    }

                    view landscape "System Landscape" {
                        direction = LR
                        include kind=system
                        impliedRelationships = true
                    }

                    view data_flow "Data Flow" {
                        direction = LR
                        animateEdges = true
                        include *
                        edges tag=data-flow
                    }

                    view model_def "Raw Model" {
                        viewer = model
                    }
                }
                """);

        Model model = engine.loadModel(modelPath);
        ViewSet views = engine.loadViews(viewsPath, model);

        ResolvedView landscape = views.get("landscape");
        assertEquals(2, landscape.nodes().size());
        assertEquals(1, landscape.edges().size());
        assertTrue(landscape.edges().getFirst().implied());

        ResolvedView dataFlow = views.get("data_flow");
        assertTrue(dataFlow.animateEdges());
        assertEquals(1, dataFlow.edges().size());
        assertEquals("writes", dataFlow.edges().getFirst().kind());

        ResolvedView modelDefinition = views.get("model_def");
        assertEquals("model", modelDefinition.viewer());

        String html = engine.renderHtml(views);
        assertTrue(html.contains("<!DOCTYPE html>"));
        assertTrue(html.contains("\"elk\":"));
        assertTrue(html.contains("\"model\":"));
        assertTrue(html.contains("\"animateEdges\":true"));
        assertTrue(html.contains("\"layout\":\"reverse\""));
        assertTrue(html.contains("\"arrowHead\":\"hollow\""));
    }
}
