package grrrrreat;

import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.ModelDslException;
import grrrrreat.model.Relationship;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModelDslTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    @Test
    void buildsCustomVocabularyHierarchyAndForwardReferences() {
        Model model = engine.loadModel("""
                model('Hospital Care') {
                    description 'Custom domain without C4 terms'

                    vocabulary('clinical') {
                        elementKind('wing') {
                            allows 'ward', 'lab'
                            tags 'facility'
                        }
                        elementKind('ward') {
                            allows 'nurse', 'monitor'
                        }
                        elementKind('lab')
                        elementKind('nurse')
                        elementKind('monitor') {
                            props protocol: 'HL7'
                        }
                        relationKind('monitors')
                        relationKind('sendsTo') {
                            tags 'telemetry'
                        }
                        relationKind('peerLink') {
                            directed false
                        }
                    }

                    def icu = wing('icu', 'ICU Wing') {
                        ward('cardiac', 'Cardiac Ward') {
                            def n1 = nurse('nurse-1', 'Charge Nurse')
                            def m1 = monitor('mon-1', 'Bedside Vitals')
                            n1.monitors(m1, 'Watches ECG')
                            m1.sendsTo('path-lab', 'Lab alerts') {
                                props priority: 'high'
                            }
                        }
                    }

                    def lab = lab('path-lab', 'Pathology Lab')
                    icu >> [to: lab, kind: 'peerLink', label: 'Specimen courier']
                }
                """);

        assertEquals("Hospital Care", model.name());
        assertEquals(5, model.elements().size());
        Element monitor = model.element("mon-1");
        assertEquals("icu/cardiac/mon-1", monitor.qualifiedId());
        assertEquals(2, monitor.depth());
        assertEquals("HL7", monitor.prop("protocol"));
        assertTrue(model.element("icu").hasTag("facility"));

        List<Relationship> rels = model.relationships();
        assertEquals(3, rels.size());
        assertEquals("path-lab", rels.get(1).target().id());
        assertEquals("high", rels.get(1).prop("priority"));
        assertTrue(rels.get(1).hasTag("telemetry"));
        assertFalse(rels.get(2).directed());
    }

    @Test
    void supportsGroovyScriptHelpersLoopsAndAdHocElements() {
        Model model = engine.loadModel("""
                def createWorker = { builder, int idx ->
                    builder.element('worker', "w-${idx}", "Worker #${idx}") {
                        props shard: idx
                    }
                }

                model('Ad-Hoc Shards') {
                    def hub = element('broker', 'hub', 'Message Hub')
                    (1..3).each { i ->
                        def w = createWorker(delegate, i)
                        hub >> w
                    }
                }
                """);

        assertEquals(4, model.elements().size());
        assertEquals(3, model.relationshipsFrom(model.element("hub")).size());
        assertEquals(2, model.element("w-2").prop("shard"));
    }

    @Test
    void supportsMultiFileIncludeAndVocabularyComposition(@TempDir Path tmp) throws IOException {
        Files.writeString(tmp.resolve("base-vocab.groovy"), """
                vocabulary('base') {
                    elementKind('zone') { allows 'node' }
                    elementKind('node')
                    relationKind('connects')
                }
                """);
        Files.writeString(tmp.resolve("extra-nodes.groovy"), """
                zone('eu', 'EU Zone') {
                    node('edge-eu', 'EU Edge')
                }
                """);
        Path mainModel = tmp.resolve("model.groovy");
        Files.writeString(mainModel, """
                model('Multi-file Geo') {
                    includeVocabulary 'base-vocab.groovy'
                    vocabulary('extra') {
                        elementKind('zone') { allows 'cache' }
                        elementKind('cache')
                    }
                    include 'extra-nodes.groovy'
                    zone('us', 'US Zone') {
                        def c = cache('us-cache', 'US Cache')
                        c.connects('edge-eu', 'Replicates')
                    }
                }
                """);

        Model model = engine.loadModel(mainModel);
        assertTrue(model.findElement("edge-eu").isPresent());
        assertTrue(model.findElement("us-cache").isPresent());
        assertEquals("edge-eu", model.relationships().getFirst().target().id());
    }

    @Test
    void enforcesNestingValidatorsAndMissingTargets() {
        ModelDslException nestingErr = assertThrows(ModelDslException.class, () -> engine.loadModel("""
                model('Bad Nesting') {
                    vocabulary('v') {
                        elementKind('parent') { allows 'child' }
                        elementKind('child')
                        elementKind('stranger')
                    }
                    parent('p', 'Parent') {
                        stranger('s', 'Stranger')
                    }
                }
                """));
        assertTrue(nestingErr.getMessage().contains("INVALID_NESTING"));

        ModelDslException customValidatorErr = assertThrows(ModelDslException.class, () -> engine.loadModel("""
                model('Bad Props') {
                    vocabulary('v') {
                        elementKind('service') {
                            validate { el -> el.prop('tier') ? null : "Service ${el.id()} missing tier" }
                        }
                    }
                    service('api', 'API')
                }
                """));
        assertTrue(customValidatorErr.getMessage().contains("missing tier"));

        ModelDslException missingTargetErr = assertThrows(ModelDslException.class, () -> engine.loadModel("""
                model('Broken Edge') {
                    vocabulary('v') {
                        elementKind('box')
                        relationKind('links')
                    }
                    def a = box('a', 'A')
                    a.links('does-not-exist', 'Broken')
                }
                """));
        assertTrue(missingTargetErr.getMessage().contains("does-not-exist"));

        ModelDslException duplicateIdErr = assertThrows(ModelDslException.class, () -> engine.loadModel("""
                model('Dup') {
                    element('box', 'dup', 'One')
                    element('box', 'dup', 'Two')
                }
                """));
        assertTrue(duplicateIdErr.getMessage().contains("Duplicate element id 'dup'"));
    }
}
