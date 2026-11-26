package grrrrreat;

import grrrrreat.model.Model;
import grrrrreat.view.LayoutConfig;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ResolvedNode;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.ViewSet;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ViewDslTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    private Model sampleModel() {
        return engine.loadModel("""
                model('Platform') {
                    vocabulary('plat') {
                        elementKind('actor')
                        elementKind('group') { allows 'service', 'db' }
                        elementKind('service')
                        elementKind('db')
                        relationKind('uses')
                        relationKind('calls')
                        relationKind('reads')
                    }

                    def user = actor('user', 'User')
                    group('core', 'Core Domain') {
                        def api = service('api', 'API') { tags 'critical'; props tier: 1 }
                        def auth = service('auth', 'Auth') { props tier: 2 }
                        def db = db('core-db', 'Core DB')
                        api.calls(auth, 'Verify token')
                        auth.reads(db, 'Load user')
                    }
                    group('analytics', 'Analytics Domain') {
                        def ingest = service('ingest', 'Ingest')
                        ingest.calls('api', 'Fetch metadata')
                    }
                    user.uses('api', 'HTTP')
                }
                """);
    }

    @Test
    void projectsImpliedRelationshipsAndScopeWithNeighbors() {
        Model model = sampleModel();
        ViewSet views = engine.loadViews("""
                views {
                    view('overview') {
                        title 'System Overview'
                        includeKind 'actor', 'group'
                        impliedRelationships true
                    }

                    view('core-scope') {
                        scope 'core', depth: 1
                        includeNeighbors depth: 1
                        exclude 'core-db'
                        nodeLabel { el -> "${el.name()} [${el.kind()}]" }
                        edgeLabel { rel -> rel.label().toUpperCase() }
                    }

                    model.elementsOfKind('group').each { g ->
                        view("only-${g.id()}") {
                            scope g.id(), depth: 1
                            includeAncestors false
                        }
                    }
                }
                """, model);

        ResolvedView overview = views.get("overview");
        Set<String> overviewIds = overview.nodes().stream().map(ResolvedNode::id).collect(Collectors.toSet());
        assertEquals(Set.of("user", "core", "analytics"), overviewIds);
        assertEquals(2, overview.edges().size());
        assertTrue(overview.edges().stream().allMatch(ResolvedEdge::implied));
        assertTrue(overview.edges().stream().anyMatch(e ->
                e.sourceId().equals("user") && e.targetId().equals("core") && e.label().equals("HTTP")));
        assertTrue(overview.edges().stream().anyMatch(e ->
                e.sourceId().equals("analytics") && e.targetId().equals("core") && e.label().equals("Fetch metadata")));

        ResolvedView coreScope = views.get("core-scope");
        Set<String> coreIds = coreScope.nodes().stream().map(ResolvedNode::id).collect(Collectors.toSet());
        assertEquals(Set.of("user", "core", "api", "auth", "ingest"), coreIds);
        assertTrue(coreScope.node("core").cluster());
        assertEquals("API [service]", coreScope.node("api").label());
        ResolvedEdge apiToAuth = coreScope.edges().stream()
                .filter(e -> e.sourceId().equals("api") && e.targetId().equals("auth"))
                .findFirst()
                .orElse(null);
        assertNotNull(apiToAuth);
        assertEquals("VERIFY TOKEN", apiToAuth.label());

        assertTrue(views.keys().containsAll(Set.of("only-core", "only-analytics")));
    }

    @Test
    void resolvesStyleCascadePrecedence() {
        Model model = sampleModel();
        ViewSet views = engine.loadViews("""
                views {
                    styles {
                        style {
                            shape 'rounded'
                            fill '#111111'
                            stroke '#aaaaaa'
                        }
                        style(kind: 'service') {
                            fill '#222222'
                        }
                        style(tag: 'critical') {
                            fill '#333333'
                        }
                        style({ el -> el.prop('tier') == 1 }) {
                            stroke '#bbbbbb'
                        }
                        style(id: 'api') {
                            fill '#444444'
                        }
                    }

                    view('styled') {
                        layout direction: 'LR', rankSpacing: 90, nodeSpacing: 55
                        includeAll()
                        style(id: 'api') {
                            fill '#555555'
                            badge 'API'
                        }
                    }
                }
                """, model);

        ResolvedView v = views.get("styled");
        assertEquals(LayoutConfig.Direction.LR, v.layout().direction());
        assertEquals(90, v.layout().rankSpacing());

        ResolvedNode api = v.node("api");
        assertEquals("#555555", api.style().fill());
        assertEquals("#bbbbbb", api.style().stroke());
        assertEquals("API", api.style().badge());

        ResolvedNode auth = v.node("auth");
        assertEquals("#222222", auth.style().fill());
        assertEquals("#aaaaaa", auth.style().stroke());
    }

    @Test
    void supportsModelViewerAndAnimatedEdgeOptions() {
        Model model = sampleModel();
        ViewSet views = engine.loadViews("""
                views {
                    styles {
                        edgeStyle(kind: 'calls') {
                            animated true
                        }
                    }

                    view('animated') {
                        animateEdges true
                        includeAll()
                    }

                    view('raw-model') {
                        title 'Raw Model'
                        viewer 'model'
                    }
                }
                """, model);

        ResolvedView animated = views.get("animated");
        assertTrue(animated.animateEdges());
        assertEquals("elk", animated.viewer());
        ResolvedEdge callEdge = animated.edges().stream()
                .filter(e -> e.kind().equals("calls"))
                .findFirst()
                .orElseThrow();
        assertEquals(Boolean.TRUE, callEdge.style().animated());

        ResolvedView rawModel = views.get("raw-model");
        assertEquals("model", rawModel.viewer());
        assertFalse(rawModel.animateEdges());
        assertEquals(model.elements().size(), rawModel.nodes().size());
    }
}
