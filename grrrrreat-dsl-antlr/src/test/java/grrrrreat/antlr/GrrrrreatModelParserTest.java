package grrrrreat.antlr;

import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.Relationship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GrrrrreatModelParserTest {

    private final GrrrrreatCompiler compiler = new GrrrrreatCompiler();

    @Test
    void parsesKeywordFreeKindsNestingForwardReferencesAndAllArrowOperators() {
        String source = """
                model "Orders Data & Control Flow" {
                    description = "Zero reserved keyword collisions"

                    vocabulary code_and_data {
                        kind package { allows class, interface, enum }
                        kind class
                        kind interface
                        kind enum
                        kind switch
                        kind table
                        kind cache
                        kind topic
                        kind file

                        relation calls [control-flow]
                        relation implements [control-flow]
                        relation reads [data-flow]
                        relation writes [data-flow]
                        relation streams [data-flow, async]
                        relation peer [undirected]
                    }

                    package pkg_orders "com.acme.orders" {
                        class ctrl "CheckoutController.java" {
                            owner = "orders-team"
                        }
                        class svc "OrderService.java" [critical] {
                            tech = "Java 25"
                        }
                        interface repo "OrderRepository.java"
                        class repo_impl "JpaOrderRepository.java"
                        enum status "OrderStatus.java"
                    }

                    switch edge_switch "Core Ingress Switch"
                    table orders_tbl "db.orders" [pii] { retentionDays = 365 }
                    cache order_cache "Redis Order Cache"
                    topic order_topic "kafka: orders.placed"
                    file daily_csv "daily_orders.csv"

                    // Forward & reverse arrows + undirected
                    ctrl -> svc : calls "submitOrder()"
                    svc -> repo : calls "saveOrder()"
                    repo_impl -> repo : implements
                    svc <- orders_tbl : reads "ResultSet<Order>"
                    svc -> order_topic : streams "OrderPlaced"
                    svc -- order_cache : peer "Replicates"
                }
                """;

        DocumentAnalysis analysis = compiler.analyze(source, "model.grr", SourceResolver.empty());
        assertFalse(analysis.hasErrors(), "Unexpected diagnostics: " + analysis.diagnostics());

        Model model = analysis.model();
        assertNotNull(model);
        assertEquals("Orders Data & Control Flow", model.name());
        assertEquals(11, model.elements().size());

        Element ctrl = model.element("ctrl");
        assertEquals("class", ctrl.kind());
        assertEquals("pkg_orders/ctrl", ctrl.qualifiedId());
        assertEquals("orders-team", ctrl.property("owner"));
        assertNotNull(ctrl.sourceSpan());

        Element svc = model.element("svc");
        assertTrue(svc.hasTag("critical"));
        assertEquals("Java 25", svc.property("tech"));

        // Verify reverse arrow (svc <- orders_tbl : reads) flipped logical source -> target
        Relationship readRelationship = model.relationships().stream()
                .filter(relationship -> relationship.kind().equals("reads"))
                .findFirst()
                .orElseThrow();
        assertEquals("orders_tbl", readRelationship.source().id());
        assertEquals("svc", readRelationship.target().id());
        assertTrue(readRelationship.hasTag("data-flow"));
        assertTrue(readRelationship.directed());

        Relationship peerRelationship = model.relationships().stream()
                .filter(relationship -> relationship.kind().equals("peer"))
                .findFirst()
                .orElseThrow();
        assertFalse(peerRelationship.directed());

        assertTrue(analysis.symbols().findDeclaration(SymbolKind.ELEMENT_KIND, "class").isPresent());
        assertTrue(analysis.symbols().findDeclaration(SymbolKind.ELEMENT, "ctrl").isPresent());
    }

    @Test
    void resolvesImportedVocabularyAndSharedModelFiles(@TempDir Path tempDirectory) throws IOException {
        Files.writeString(tempDirectory.resolve("vocab.grr"), """
                vocabulary shared {
                    kind service
                    kind datastore
                    relation writesTo
                }
                """);
        Path modelFile = tempDirectory.resolve("main.grr");
        Files.writeString(modelFile, """
                model "Imported" {
                    import "vocab.grr"
                    service api "Orders API"
                    datastore db "Orders DB"
                    api -> db : writesTo "INSERT"
                }
                """);

        DocumentAnalysis analysis = compiler.compileModel(modelFile);
        assertFalse(analysis.hasErrors(), "Unexpected diagnostics: " + analysis.diagnostics());
        assertEquals(2, analysis.model().elements().size());
        assertEquals(1, analysis.model().relationships().size());
    }
}
