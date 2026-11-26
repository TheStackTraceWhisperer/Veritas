package grrrrreat;

import grrrrreat.dsl.ElementRef;
import grrrrreat.dsl.ModelBuilder;
import grrrrreat.dsl.ViewBuilder;
import grrrrreat.ext.ImpliedRelationshipStrategy;
import grrrrreat.ext.ModelExtension;
import grrrrreat.ext.ViewExtension;
import grrrrreat.ext.ViewTransform;
import grrrrreat.model.ElementKind;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.RelationKind;
import grrrrreat.model.ValidationIssue;
import grrrrreat.model.Vocabulary;
import grrrrreat.render.HtmlViewer;
import grrrrreat.render.WebAsset;
import grrrrreat.view.EdgeStyle;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ResolvedNode;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.Style;
import grrrrreat.view.ViewSet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class ExtensibilityTest {

    @Test
    void supportsPureJavaExtensionsTransformsStrategyAndCustomHtmlViewer() {
        ModelExtension slaModelExt = new ModelExtension() {
            @Override
            public String name() {
                return "sla-ext";
            }

            @Override
            public Vocabulary vocabulary() {
                return Vocabulary.builder("sla-vocab")
                        .elementKind(ElementKind.builder("capability").defaultProp("sla", 99.9).build())
                        .relationKind(RelationKind.builder("dependsOn").build())
                        .build();
            }

            @Override
            public Map<String, BiFunction<Object, Object[], Object>> modelMacros() {
                return Map.of("slaPair", (builderObj, args) -> {
                    ModelBuilder mb = (ModelBuilder) builderObj;
                    String prefix = args[0].toString();
                    ElementRef primary = mb.declareElement("capability", prefix + "-primary", prefix + " Primary");
                    ElementRef standby = mb.declareElement("capability", prefix + "-standby", prefix + " Standby");
                    mb.relate(primary, standby, "dependsOn", "Failover sync");
                    return List.of(primary, standby);
                });
            }

            @Override
            public List<Function<Model, List<ValidationIssue>>> validators() {
                return List.of(model -> model.elementsOfKind("capability").stream()
                        .filter(el -> el.prop("sla") == null)
                        .map(el -> ValidationIssue.error("MISSING_SLA", "Missing sla on " + el.id(), el.id()))
                        .toList());
            }
        };

        ViewExtension badgeViewExt = new ViewExtension() {
            @Override
            public String name() {
                return "badge-ext";
            }

            @Override
            public Map<String, BiFunction<Object, Object[], Object>> viewMacros() {
                return Map.of("focusTag", (vbObj, args) -> {
                    ViewBuilder vb = (ViewBuilder) vbObj;
                    String tag = args[0].toString();
                    vb.includeTag(tag);
                    vb.ext("focusedTag", tag);
                    return null;
                });
            }

            @Override
            public List<ViewTransform> transforms() {
                return List.of((view, model) -> {
                    List<ResolvedNode> updated = view.nodes().stream()
                            .map(n -> {
                                Object sla = n.element().prop("sla");
                                return sla != null
                                        ? n.withStyle(n.style().merge(Style.builder().badge(sla + "%").build()))
                                        : n;
                            })
                            .toList();
                    return view.withNodesAndEdges(updated, view.edges());
                });
            }
        };

        ImpliedRelationshipStrategy countStrategy = (src, tgt, rels, fmt) -> List.of(
                new ResolvedEdge(
                        "cnt:" + src.id() + "->" + tgt.id(),
                        src.id(),
                        tgt.id(),
                        "aggregated",
                        rels.size() + " links",
                        true,
                        true,
                        rels,
                        EdgeStyle.EMPTY,
                        Map.of()
                )
        );

        HtmlViewer tableViewer = new HtmlViewer() {
            @Override
            public String name() {
                return "table";
            }

            @Override
            public List<WebAsset> assets() {
                return List.of(
                        WebAsset.cdnScript("https://cdn.jsdelivr.net/npm/example-table@1.0.0/table.min.js"),
                        WebAsset.inlineStylesheet(".custom-table { border-collapse: collapse; margin: 24px; }")
                );
            }

            @Override
            public String renderFunctionJs() {
                return """
                        (el, vd, helpers) => {
                          const rows = vd.nodes.map(n => `<tr data-element-id="${helpers.escapeHtml(n.id)}"><td>${helpers.escapeHtml(n.name)}</td><td>${helpers.escapeHtml(n.kind)}</td></tr>`).join('');
                          el.innerHTML = `<table class="custom-table"><tbody>${rows}</tbody></table>`;
                        }
                        """;
            }
        };

        GrrrrreatEngine engine = GrrrrreatEngine.builder()
                .registerExtension(slaModelExt)
                .registerViewExtension(badgeViewExt)
                .registerViewer(tableViewer)
                .build();

        Model model = engine.loadModel("""
                model('HA Capabilities') {
                    slaPair('checkout')
                    capability('frontdoor', 'Edge Router') {
                        tags 'entry'
                        props sla: 99.99
                    }
                    element('frontdoor').dependsOn('checkout-primary', 'Routes')
                }
                """);

        ViewSet views = engine.loadViews("""
                views {
                    view('ha-table') {
                        viewer 'table'
                        focusTag 'entry'
                        include 'checkout-primary', 'checkout-standby'
                    }
                    view('ha-graph') {
                        focusTag 'entry'
                        include 'checkout-primary', 'checkout-standby'
                    }
                }
                """, model);

        ResolvedView haTable = views.get("ha-table");
        assertEquals("table", haTable.viewer());
        assertEquals("entry", haTable.extensions().get("focusedTag"));
        assertEquals("99.99%", haTable.node("frontdoor").style().badge());

        String tableHtml = engine.renderHtml(haTable);
        assertTrue(tableHtml.contains("https://cdn.jsdelivr.net/npm/example-table@1.0.0/table.min.js"));
        assertTrue(tableHtml.contains(".custom-table { border-collapse: collapse; margin: 24px; }"));
        assertTrue(tableHtml.contains("\"table\": (el, vd, helpers)"));

        // Bundle deduplicates assets and includes both 'elk' and 'table' viewers
        String bundleHtml = engine.renderHtml(views);
        assertTrue(bundleHtml.contains("\"elk\":"));
        assertTrue(bundleHtml.contains("\"table\":"));

        // Verify custom validator catches null sla override
        assertThrows(ModelDslException.class, () -> engine.loadModel("""
                model('Invalid HA') {
                    capability('broken', 'Broken Cap') {
                        props sla: null
                    }
                }
                """));

        List<ResolvedEdge> aggEdges = countStrategy.aggregate(
                model.element("frontdoor"),
                model.element("checkout-primary"),
                model.relationshipsFrom(model.element("frontdoor")),
                r -> r.label()
        );
        assertEquals("1 links", aggEdges.getFirst().label());
    }
}
