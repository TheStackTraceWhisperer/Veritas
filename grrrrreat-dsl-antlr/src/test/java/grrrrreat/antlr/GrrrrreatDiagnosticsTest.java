package grrrrreat.antlr;

import grrrrreat.model.validation.ValidationIssue;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GrrrrreatDiagnosticsTest {

    private final GrrrrreatCompiler compiler = new GrrrrreatCompiler();

    @Test
    void reportsExactSpansAndQuickFixesForMisspelledKindsRelationsAndEndpoints() {
        String source = """
                model "Broken" {
                    vocabulary v {
                        kind package { allows class }
                        kind class
                        kind table
                        relation calls
                    }

                    package p "com.acme" {
                        calss ctrl "Controller"
                        table bad_nested "ShouldFailNesting"
                    }

                    ctrl -> ctrll : cals "typo target and relation"
                }
                """;

        DocumentAnalysis analysis = compiler.analyze(source, "broken.grr", SourceResolver.empty());
        assertTrue(analysis.hasErrors());

        List<String> codes = analysis.diagnostics().stream().map(ValidationIssue::code).toList();
        assertTrue(codes.contains("UNKNOWN_ELEMENT_KIND"), "Missing UNKNOWN_ELEMENT_KIND: " + codes);
        assertTrue(codes.contains("INVALID_NESTING"), "Missing INVALID_NESTING: " + codes);
        assertTrue(codes.contains("UNKNOWN_RELATION_KIND"), "Missing UNKNOWN_RELATION_KIND: " + codes);
        assertTrue(codes.contains("UNKNOWN_ELEMENT_REF"), "Missing UNKNOWN_ELEMENT_REF: " + codes);

        ValidationIssue kindError = analysis.diagnostics().stream()
                .filter(diagnostic -> diagnostic.code().equals("UNKNOWN_ELEMENT_KIND"))
                .findFirst().orElseThrow();
        assertEquals(10, kindError.span().startLine());
        assertTrue(kindError.message().contains("Did you mean 'class'?"));

        // Verify QuickFixes exist for calss -> class, cals -> calls, ctrll -> ctrl
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix ->
                quickFix.diagnosticCode().equals("UNKNOWN_ELEMENT_KIND") && quickFix.replacement().equals("class")));
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix ->
                quickFix.diagnosticCode().equals("UNKNOWN_RELATION_KIND") && quickFix.replacement().equals("calls")));
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix ->
                quickFix.diagnosticCode().equals("UNKNOWN_ELEMENT_REF") && quickFix.replacement().equals("ctrl")));
    }

    @Test
    void reportsSyntaxErrorsDuplicateIdsAndMissingImports() {
        String source = """
                import "does-not-exist.grr"
                model "Syntax & Dups" {
                    vocabulary v { kind service }
                    service a "One"
                    service a "Duplicate"
                    service b "Unclosed
                }
                """;

        DocumentAnalysis analysis = compiler.analyze(source, "bad.grr", SourceResolver.empty());
        List<String> codes = analysis.diagnostics().stream().map(ValidationIssue::code).toList();
        assertTrue(codes.contains("IMPORT_NOT_FOUND"));
        assertTrue(codes.contains("DUPLICATE_ELEMENT_ID"));
        assertTrue(codes.contains("SYNTAX_ERROR"));
    }

    @Test
    void reportsUnknownViewReferencesAndViewerTypos() {
        String source = """
                model "V" {
                    vocabulary v { kind service }
                    service api "API"
                }
                views {
                    view main "Main" {
                        viewer = elkk
                        theme = missingTheme
                        scope apii depth=1
                        node kind=servcie { shape = "box" }
                    }
                }
                """;

        DocumentAnalysis analysis = compiler.analyze(source, "views.grr", SourceResolver.empty());
        List<String> codes = analysis.diagnostics().stream().map(ValidationIssue::code).toList();
        assertTrue(codes.contains("UNKNOWN_VIEWER"));
        assertTrue(codes.contains("UNKNOWN_THEME"));
        assertTrue(codes.contains("UNKNOWN_ELEMENT_REF"));
        assertTrue(codes.contains("UNKNOWN_ELEMENT_KIND"));
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix -> quickFix.replacement().equals("elk")));
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix -> quickFix.replacement().equals("api")));
        assertTrue(analysis.quickFixes().stream().anyMatch(quickFix -> quickFix.replacement().equals("service")));
    }
}
