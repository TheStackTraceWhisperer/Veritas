package veritas;

import veritas.model.Element;
import veritas.model.Model;
import veritas.model.Relationship;
import veritas.model.validation.SourceSpan;
import veritas.model.validation.ValidationIssue;
import veritas.model.vocabulary.ElementKind;
import veritas.model.vocabulary.RelationKind;
import veritas.model.vocabulary.Vocabulary;
import veritas.render.HtmlRenderer;
import veritas.render.viewer.CytoscapeGraphViewer;
import veritas.render.viewer.ForceDirectedGraphViewer;
import veritas.render.viewer.ThreeDimensionalForceGraphViewer;
import veritas.view.ResolvedView;
import veritas.view.ViewSet;
import veritas.view.ViewSpecification;
import veritas.view.projection.ViewProjector;
import veritas.view.style.CanvasStyle;
import veritas.view.style.Style;
import veritas.view.style.StyleRule;
import veritas.view.style.Theme;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that {@code veritas-core} models, validates with {@link SourceSpan}s, projects views,
 * and renders HTML independently with zero runtime dependencies.
 */
class CoreModelAndHtmlTest {

    @Test
    void validatesWithSourceSpansAndRendersHtml() {
        Vocabulary vocabulary = Vocabulary.builder("core-vocab")
                .elementKind(ElementKind.builder("service").allowedChild("module").build())
                .elementKind(ElementKind.builder("module").build())
                .relationKind(RelationKind.builder("calls").build())
                .build();

        SourceSpan serviceSpan = new SourceSpan("model.vrt", 4, 5, 4, 28);
        SourceSpan badSpan = new SourceSpan("model.vrt", 5, 9, 5, 32);
        SourceSpan relationshipSpan = new SourceSpan("model.vrt", 7, 5, 7, 25);

        Element service = new Element("orders", "service", "Orders", "", null, Set.of(), Map.of(), serviceSpan);
        Element invalidChild = new Element("bad", "unknownKind", "Bad", "", service, Set.of(), Map.of(), badSpan);
        Relationship invalidRelationship = new Relationship(
                "rel-1", service, invalidChild, "typoRel", "calls", true, Set.of(), Map.of(), relationshipSpan);

        Model model = new Model("Core", "", vocabulary, List.of(service),
                Map.of("orders", service, "bad", invalidChild), List.of(invalidRelationship), Map.of());

        List<ValidationIssue> issues = model.validate();
        assertEquals(3, issues.size());
        assertEquals(badSpan, issues.get(0).span());
        assertEquals("UNKNOWN_ELEMENT_KIND", issues.get(0).code());
        assertEquals("INVALID_NESTING", issues.get(1).code());
        assertEquals(relationshipSpan, issues.get(2).span());
        assertEquals("UNKNOWN_RELATION_KIND", issues.get(2).code());

        ViewSpecification specification = ViewSpecification.builder("overview").title("Core Overview").build();
        ResolvedView view = new ViewProjector().project(model, specification, Map.of(), null, List.of());
        String html = new HtmlRenderer().renderBundle(new ViewSet(model, Map.of(), Map.of("overview", view)));
        assertTrue(html.contains("<!DOCTYPE html>"));
        assertTrue(html.contains("\"id\":\"orders\""));
    }

    @Test
    void injectsFontAwesomeAndCustomIconFontStylesheets() {
        Vocabulary vocabulary = Vocabulary.builder("core-vocab")
                .elementKind(ElementKind.builder("service").build())
                .build();
        Element service = new Element(
                "orders", "service", "Orders", "", null, Set.of(), Map.of(), null);
        Model model = new Model(
                "Icons", "", vocabulary, List.of(service), Map.of("orders", service), List.of(), Map.of());

        String customIconFontUrl = "https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css";
        Theme theme = Theme.builder("icons")
                .canvas(CanvasStyle.builder().extra("iconFont", customIconFontUrl).build())
                .nodeRule(new StyleRule(
                        1,
                        element -> "service".equals(element.kind()),
                        Style.builder().icon("fa-solid fa-server").build()
                ))
                .build();

        ViewSpecification specification = ViewSpecification.builder("overview").title("Icons Overview").build();
        ResolvedView view = new ViewProjector().project(model, specification, Map.of("icons", theme), "icons", List.of());
        String html = new HtmlRenderer().renderBundle(new ViewSet(model, Map.of("icons", theme), Map.of("overview", view)));

        assertTrue(html.contains(HtmlRenderer.FONT_AWESOME_CSS_URL));
        assertTrue(html.contains(customIconFontUrl));
        assertTrue(html.contains("\"icon\":\"fa-solid fa-server\""));
        assertTrue(html.contains("renderIconHtml"));
    }

    @Test
    void loadsViewerAssetsOnDemandAndSupportsAllBuiltInViewers() {
        HtmlRenderer renderer = new HtmlRenderer();
        assertEquals(Set.of("elk", "force", "cytoscape", "force3d", "model"), renderer.supportedViewers());

        Vocabulary vocabulary = Vocabulary.builder("core-vocab")
                .elementKind(ElementKind.builder("service").build())
                .build();
        Element service = new Element("orders", "service", "Orders", "", null, Set.of(), Map.of(), null);
        Model model = new Model("Viewers", "", vocabulary, List.of(service), Map.of("orders", service), List.of(), Map.of());

        ViewProjector projector = new ViewProjector();
        ResolvedView elkView = projector.project(
                model, ViewSpecification.builder("elk-only").viewer("elk").build(), Map.of(), null, List.of());
        String elkOnlyHtml = renderer.renderBundle(new ViewSet(model, Map.of(), Map.of("elk-only", elkView)));
        assertFalse(elkOnlyHtml.contains(ForceDirectedGraphViewer.CDN_URL));
        assertFalse(elkOnlyHtml.contains(CytoscapeGraphViewer.CDN_URL));
        assertFalse(elkOnlyHtml.contains(ThreeDimensionalForceGraphViewer.THREE_CDN_URL));

        ResolvedView forceView = projector.project(
                model, ViewSpecification.builder("force").viewer("force").build(), Map.of(), null, List.of());
        ResolvedView cytoscapeView = projector.project(
                model, ViewSpecification.builder("cy").viewer("cytoscape").build(), Map.of(), null, List.of());
        ResolvedView threeDView = projector.project(
                model, ViewSpecification.builder("f3d").viewer("force3d").build(), Map.of(), null, List.of());
        String multiViewerHtml = renderer.renderBundle(new ViewSet(
                model, Map.of(), Map.of("force", forceView, "cy", cytoscapeView, "f3d", threeDView)));
        assertTrue(multiViewerHtml.contains(ForceDirectedGraphViewer.CDN_URL));
        assertTrue(multiViewerHtml.contains(CytoscapeGraphViewer.CDN_URL));
        assertTrue(multiViewerHtml.contains(ThreeDimensionalForceGraphViewer.THREE_CDN_URL));
        assertTrue(multiViewerHtml.contains(ThreeDimensionalForceGraphViewer.CDN_URL));
        assertTrue(multiViewerHtml.contains("f3dGizmo"));
        assertTrue(multiViewerHtml.contains("f3dPlanesBtn"));
        assertTrue(multiViewerHtml.contains("f3dPlaneLabelsBtn"));
        assertTrue(multiViewerHtml.contains("f3dEdgeLabelsBtn"));
        assertTrue(multiViewerHtml.contains("f3dEdgeLabelsLayer"));
        assertTrue(multiViewerHtml.contains("f3dRoutingSelect"));
        assertTrue(multiViewerHtml.contains("buildOrthogonalCurve3"));
        assertTrue(multiViewerHtml.contains("buildSplineCurve3"));
        assertTrue(multiViewerHtml.contains("controlType: 'orbit'"));
        assertTrue(multiViewerHtml.contains("GridHelper"));
    }
}
