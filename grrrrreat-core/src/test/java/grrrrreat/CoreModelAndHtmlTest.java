package grrrrreat;

import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.Relationship;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.ElementKind;
import grrrrreat.model.vocabulary.RelationKind;
import grrrrreat.model.vocabulary.Vocabulary;
import grrrrreat.render.HtmlRenderer;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;
import grrrrreat.view.ViewSpecification;
import grrrrreat.view.projection.ViewProjector;
import grrrrreat.view.style.CanvasStyle;
import grrrrreat.view.style.Style;
import grrrrreat.view.style.StyleRule;
import grrrrreat.view.style.Theme;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that {@code grrrrreat-core} models, validates with {@link SourceSpan}s, projects views,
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

        SourceSpan serviceSpan = new SourceSpan("model.grr", 4, 5, 4, 28);
        SourceSpan badSpan = new SourceSpan("model.grr", 5, 9, 5, 32);
        SourceSpan relationshipSpan = new SourceSpan("model.grr", 7, 5, 7, 25);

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
}
