package grrrrreat;

import grrrrreat.ext.ViewTransform;
import grrrrreat.model.Model;
import grrrrreat.render.HtmlViewer;
import grrrrreat.view.ResolvedNode;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies pure Java 25 consumption of the library-first {@link GrrrrreatEngine} API.
 */
class JavaLibraryApiTest {

    @Test
    void loadsExamplesAndAppliesJavaExtensionsFromPureJava() {
        ViewTransform annotateNodes = (view, model) -> {
            List<ResolvedNode> updated = view.nodes().stream()
                    .map(n -> n.withLabel(n.label() + " *", n.sublabel()))
                    .toList();
            return view.withNodesAndEdges(updated, view.edges());
        };

        HtmlViewer listViewer = new HtmlViewer() {
            @Override
            public String name() {
                return "node-list";
            }

            @Override
            public String renderFunctionJs() {
                return "(el, vd, h) => { el.innerHTML = '<ul>' + vd.nodes.map(n => `<li>${h.escapeHtml(n.label)}</li>`).join('') + '</ul>'; }";
            }
        };

        GrrrrreatEngine engine = GrrrrreatEngine.builder()
                .registerTransform(annotateNodes)
                .registerViewer(listViewer)
                .build();

        Model commerce = engine.loadModel(TestPaths.repoPath("examples/commerce/model.groovy"));
        assertTrue(commerce.validate().isEmpty());
        assertEquals("Order Service", commerce.element("orders").name());

        ViewSet views = engine.loadViews(TestPaths.repoPath("examples/commerce/views.groovy"), commerce);
        ResolvedView landscape = views.get("landscape");
        String singleHtml = engine.renderHtml(landscape);
        String bundleHtml = engine.renderHtml(views);

        assertTrue(singleHtml.contains("Commerce Domain *"));
        assertTrue(bundleHtml.contains("Commerce Domain *"));
        assertTrue(engine.supportedViewers().contains("elk"));
        assertTrue(engine.supportedViewers().contains("node-list"));
    }
}
