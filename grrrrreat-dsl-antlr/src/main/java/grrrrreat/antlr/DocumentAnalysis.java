package grrrrreat.antlr;

import grrrrreat.antlr.diagnostic.QuickFix;
import grrrrreat.antlr.symbol.SymbolTable;
import grrrrreat.model.Model;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.Vocabulary;
import grrrrreat.view.ViewSet;

import java.util.List;
import java.util.Objects;

/**
 * Full semantic analysis result for a {@code .grr} file, produced even when syntax or semantic errors exist.
 */
public record DocumentAnalysis(
        String sourceName,
        Model model,
        ViewSet viewSet,
        Vocabulary vocabulary,
        List<ValidationIssue> diagnostics,
        List<QuickFix> quickFixes,
        SymbolTable symbols
) {
    public DocumentAnalysis {
        diagnostics = List.copyOf(diagnostics == null ? List.of() : diagnostics);
        quickFixes = List.copyOf(quickFixes == null ? List.of() : quickFixes);
        Objects.requireNonNull(symbols, "symbols must not be null");
    }

    public boolean hasErrors() {
        return diagnostics.stream()
                .anyMatch(diagnostic -> diagnostic.severity() == ValidationIssue.Severity.ERROR);
    }

    public List<ValidationIssue> diagnosticsForSource(String targetSourceName) {
        return diagnostics.stream()
                .filter(diagnostic -> diagnostic.span() == null
                        || Objects.equals(diagnostic.span().sourceName(), targetSourceName))
                .toList();
    }
}
