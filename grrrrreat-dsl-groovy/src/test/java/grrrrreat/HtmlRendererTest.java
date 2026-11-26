package grrrrreat;

import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.render.ElkGraphViewer;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HtmlRendererTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    @Test
    void rendersSingleViewAndMultiViewBundleWithElkCdnFlowAnimationAndSafeJson() {
        Model model = engine.loadModel("""
                model('Script Escape </script> & Demo') {
                    vocabulary('v') {
                        elementKind('zone') { allows 'svc', 'zone' }
                        elementKind('svc')
                        relationKind('calls')
                    }
                    zone('outer', 'Outer & Co') {
                        zone('inner', 'Inner Cluster') {
                            def a = svc('a', 'Service "A"') {
                                description 'Uses </script> safely'
                            }
                            def b = svc('b', 'Service <B>')
                            a.calls(b, 'A -> B & more') {
                                tags 'async'
                                props protocol: 'gRPC'
                            }
                            b.calls(a, 'Cycle back')
                        }
                        def c = svc('c', 'Service C')
                        element('b').calls(c, 'To C')
                    }
                }
                """);

        ViewSet views = engine.loadViews("""
                views {
                    styles {
                        style(kind: 'svc') { shape 'hexagon'; fill '#e0f2fe'; stroke '#0284c7' }
                        edgeStyle(kind: 'calls') { stroke '#0f172a' }
                        edgeStyle(tag: 'async') { animated true }
                    }
                    view('main') {
                        title 'Main </script> View'
                        layout direction: 'LR'
                        animateEdges true
                        includeAll()
                    }
                }
                """, model);

        ResolvedView mainView = views.get("main");

        String singleHtml = engine.renderHtml(mainView);
        assertTrue(singleHtml.contains("<!DOCTYPE html>"));
        assertTrue(singleHtml.contains("<script src=\"" + ElkGraphViewer.CDN_URL + "\"></script>"));
        assertTrue(singleHtml.contains("class=\"single-view\""));
        assertTrue(singleHtml.contains("\"key\":\"main\""));
        assertTrue(singleHtml.contains("\"animateEdges\":true"));
        assertTrue(singleHtml.contains("\"animated\":true"));
        assertTrue(singleHtml.contains("grrrrreat-edge-flow"));
        assertTrue(singleHtml.contains("edge-flow-line"));
        assertTrue(singleHtml.contains("id=\"flowAnimBtn\""));
        assertTrue(singleHtml.contains("\\u003c/script\\u003e"));
        assertFalse(singleHtml.contains("Uses </script> safely"));

        String bundleHtml = engine.renderHtml(views);
        assertTrue(bundleHtml.contains("class=\"with-sidebar\""));
        assertTrue(bundleHtml.contains("Views (1)"));
        assertTrue(bundleHtml.contains("const VIEWERS ="));
        assertEquals(Set.of("elk", "model"), engine.supportedViewers());
    }

    @Test
    void rendersModelListingViewerWithoutElkCdnDependency() {
        Model model = engine.loadModel("""
                model('Catalog Demo') {
                    vocabulary('v') {
                        elementKind('domain') { allows 'svc' }
                        elementKind('svc')
                        relationKind('calls')
                    }
                    domain('core', 'Core Domain') {
                        def api = svc('api', 'Orders API') {
                            tags 'http'
                            props owner: 'orders-team'
                        }
                        def pay = svc('pay', 'Payments')
                        api.calls(pay, 'Charges card') {
                            tags 'sync'
                            props protocol: 'gRPC'
                        }
                    }
                }
                """);

        ViewSet views = engine.loadViews("""
                views {
                    view('raw-model') {
                        title 'Raw Model Definition'
                        viewer 'model'
                    }
                    view('graph') {
                        includeAll()
                    }
                }
                """, model);

        ResolvedView modelView = views.get("raw-model");
        String standaloneModelHtml = engine.renderHtml(modelView);
        assertTrue(standaloneModelHtml.contains("\"viewer\":\"model\""));
        assertTrue(standaloneModelHtml.contains("\"qualifiedId\":\"core/api\""));
        assertTrue(standaloneModelHtml.contains("\"depth\":1"));
        assertTrue(standaloneModelHtml.contains("\"tags\":[\"sync\"]"));
        assertTrue(standaloneModelHtml.contains("\"protocol\":\"gRPC\""));
        assertTrue(standaloneModelHtml.contains("Structured Tables"));
        assertTrue(standaloneModelHtml.contains("Raw JSON"));
        // Standalone model listing requires no external ELK CDN script
        assertFalse(standaloneModelHtml.contains(ElkGraphViewer.CDN_URL));

        // Bundle combining both elk and model views includes both viewers
        String bundleHtml = engine.renderHtml(views);
        assertTrue(bundleHtml.contains("\"model\":"));
        assertTrue(bundleHtml.contains("\"elk\":"));
        assertTrue(bundleHtml.contains(ElkGraphViewer.CDN_URL));
    }

    @Test
    void handlesEmptySingleNodeAndUnknownViewerGracefully() {
        Model model = engine.loadModel("""
                model('Minimal') {
                    element('box', 'solo', 'Solo Node')
                }
                """);
        ViewSet views = engine.loadViews("""
                views {
                    view('empty') {
                        include { false }
                    }
                    view('single') {
                        include 'solo'
                    }
                    view('bad-viewer') {
                        viewer 'does-not-exist'
                        include 'solo'
                    }
                }
                """, model);

        String emptyHtml = engine.renderHtml(views.get("empty"));
        assertTrue(emptyHtml.contains("<!DOCTYPE html>"));
        assertTrue(emptyHtml.contains("\"nodes\":[]"));

        String singleHtml = engine.renderHtml(views.get("single"));
        assertTrue(singleHtml.contains("\"id\":\"solo\""));

        ModelDslException err = assertThrows(ModelDslException.class,
                () -> engine.renderHtml(views.get("bad-viewer")));
        assertTrue(err.getMessage().contains("does-not-exist"));
    }

    @Test
    void rendersBothExampleDomainsEndToEnd() {
        for (String example : List.of("commerce", "data-pipeline")) {
            Model model = engine.loadModel(TestPaths.repoPath("examples/" + example + "/model.groovy"));
            ViewSet views = engine.loadViews(TestPaths.repoPath("examples/" + example + "/views.groovy"), model);
            assertFalse(views.keys().isEmpty(), "Example " + example + " must define views");
            assertTrue(views.keys().contains("model-definition"), "Example " + example + " should include model-definition view");

            String bundle = engine.renderHtml(views);
            assertTrue(bundle.contains("<!DOCTYPE html>"));
            assertTrue(bundle.contains(ElkGraphViewer.CDN_URL));
            assertTrue(bundle.contains("\"model\":"));
            for (ResolvedView v : views.all()) {
                assertTrue(bundle.contains("data-view-key=\"" + v.key() + "\""));
            }
        }
    }
}
