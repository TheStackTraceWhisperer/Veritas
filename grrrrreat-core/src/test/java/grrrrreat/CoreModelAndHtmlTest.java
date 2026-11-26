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
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that {@code grrrrreat-core} models, validates with {@link SourceSpan}s, projects views,
 * and renders HTML with zero Groovy dependency on the classpath.
 */
class CoreModelAndHtmlTest {

    @Test
    void validatesWithSourceSpansAndRendersHtmlWithoutGroovy() {
        Vocabulary vocabulary = Vocabulary.builder("core-vocab")
                .elementKind(ElementKind.builder("service").allowChildren("module").build())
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
}
