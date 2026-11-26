package grrrrreat.antlr.compiler;

import grrrrreat.antlr.SourceResolver;
import grrrrreat.antlr.diagnostic.DidYouMean;
import grrrrreat.antlr.diagnostic.QuickFix;
import grrrrreat.antlr.symbol.SymbolTable;
import grrrrreat.model.Model;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.ElementKind;
import grrrrreat.model.vocabulary.RelationKind;
import grrrrreat.model.vocabulary.Vocabulary;
import grrrrreat.view.style.Theme;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Shared compilation state, symbol table, diagnostics, and Levenshtein quick-fix helpers
 * for a single {@link CompilationPipeline} invocation.
 */
final class CompilationContext {

    final String rootSourceName;
    final SourceResolver resolver;
    final Model externalModel;
    final Set<String> registeredViewers;
    final Set<String> visitedSources = new HashSet<>();

    final Map<String, ElementKind> elementKinds = new LinkedHashMap<>();
    final Map<String, RelationKind> relationKinds = new LinkedHashMap<>();
    String vocabularyName = "default";

    String modelName;
    String modelDescription = "";
    final Map<String, Object> modelProperties = new LinkedHashMap<>();
    final Map<String, ElementSpecification> elementSpecificationsById = new LinkedHashMap<>();
    final List<ElementSpecification> rootSpecifications = new ArrayList<>();
    final List<PendingRelationship> pendingRelationships = new ArrayList<>();

    final Map<String, Theme.Builder> themeBuilders = new LinkedHashMap<>();
    final List<PendingView> pendingViews = new ArrayList<>();
    String defaultThemeName = "default";

    final List<ValidationIssue> diagnostics = new ArrayList<>();
    final List<QuickFix> quickFixes = new ArrayList<>();
    final SymbolTable symbols = new SymbolTable();
    final Set<String> reportedUnknownElementIds = new HashSet<>();
    final Set<String> reportedUnknownRelationIds = new HashSet<>();

    CompilationContext(
            String rootSourceName,
            SourceResolver resolver,
            Model externalModel,
            Set<String> registeredViewers
    ) {
        this.rootSourceName = rootSourceName;
        this.resolver = resolver;
        this.externalModel = externalModel;
        this.registeredViewers = registeredViewers;
        if (externalModel != null) {
            externalModel.vocabulary().elementKinds().values()
                    .forEach(elementKind -> elementKinds.put(elementKind.name(), elementKind));
            externalModel.vocabulary().relationKinds().values()
                    .forEach(relationKind -> relationKinds.put(relationKind.name(), relationKind));
            if (!externalModel.vocabulary().name().isBlank()) {
                this.vocabularyName = externalModel.vocabulary().name();
            }
        }
    }

    Vocabulary buildVocabulary() {
        Vocabulary.Builder vocabularyBuilder = Vocabulary.builder(vocabularyName);
        elementKinds.values().forEach(vocabularyBuilder::elementKind);
        relationKinds.values().forEach(vocabularyBuilder::relationKind);
        return vocabularyBuilder.build();
    }

    void reportUnknownElementKind(String kind, String targetId, SourceSpan span, String contextSuffix) {
        Optional<String> suggestion = DidYouMean.closest(kind, elementKinds.keySet());
        String message = "Unknown element kind '" + kind + "'" + contextSuffix
                + suggestion.map(candidate -> " (Did you mean '" + candidate + "'?)").orElse("");
        diagnostics.add(ValidationIssue.error("UNKNOWN_ELEMENT_KIND", message, targetId, span));
        suggestion.ifPresent(candidate -> quickFixes.add(new QuickFix(
                "Replace '" + kind + "' with '" + candidate + "'", span, candidate, "UNKNOWN_ELEMENT_KIND")));
    }

    void reportUnknownRelationKind(String relationKind, String targetId, SourceSpan span, String contextSuffix) {
        Optional<String> suggestion = DidYouMean.closest(relationKind, relationKinds.keySet());
        String message = "Unknown relation kind '" + relationKind + "'" + contextSuffix
                + suggestion.map(candidate -> " (Did you mean '" + candidate + "'?)").orElse("");
        diagnostics.add(ValidationIssue.error("UNKNOWN_RELATION_KIND", message, targetId, span));
        suggestion.ifPresent(candidate -> quickFixes.add(new QuickFix(
                "Replace '" + relationKind + "' with '" + candidate + "'", span, candidate, "UNKNOWN_RELATION_KIND")));
    }

    void reportUnknownElementReference(String id, SourceSpan span, Collection<String> knownIds) {
        Optional<String> suggestion = DidYouMean.closest(id, knownIds);
        String message = "Unknown element '" + id + "'"
                + suggestion.map(candidate -> " (Did you mean '" + candidate + "'?)").orElse("");
        diagnostics.add(ValidationIssue.error("UNKNOWN_ELEMENT_REF", message, id, span));
        suggestion.ifPresent(candidate -> quickFixes.add(new QuickFix(
                "Replace '" + id + "' with '" + candidate + "'", span, candidate, "UNKNOWN_ELEMENT_REF")));
    }

    void reportUnknownTheme(String themeName, SourceSpan span) {
        Optional<String> suggestion = DidYouMean.closest(themeName, themeBuilders.keySet());
        String message = "Unknown theme '" + themeName + "'"
                + suggestion.map(candidate -> " (Did you mean '" + candidate + "'?)").orElse("");
        diagnostics.add(ValidationIssue.error("UNKNOWN_THEME", message, themeName, span));
        suggestion.ifPresent(candidate -> quickFixes.add(new QuickFix(
                "Replace theme '" + themeName + "' with '" + candidate + "'", span, candidate, "UNKNOWN_THEME")));
    }

    void reportUnknownViewer(String viewerName, String viewKey, SourceSpan span) {
        Optional<String> suggestion = DidYouMean.closest(viewerName, registeredViewers);
        String message = "Unknown viewer '" + viewerName + "'"
                + suggestion.map(candidate -> " (Did you mean '" + candidate + "'?)").orElse("");
        diagnostics.add(ValidationIssue.error("UNKNOWN_VIEWER", message, viewKey, span));
        suggestion.ifPresent(candidate -> quickFixes.add(new QuickFix(
                "Replace viewer '" + viewerName + "' with '" + candidate + "'", span, candidate, "UNKNOWN_VIEWER")));
    }
}
