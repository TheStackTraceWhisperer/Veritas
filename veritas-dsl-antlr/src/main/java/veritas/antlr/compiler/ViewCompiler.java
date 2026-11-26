package veritas.antlr.compiler;

import veritas.antlr.generated.VeritasParser;
import veritas.antlr.symbol.SymbolKind;
import veritas.model.Model;
import veritas.model.validation.SourceSpan;
import veritas.model.validation.ValidationIssue;
import veritas.view.LayoutConfiguration;
import veritas.view.ResolvedView;
import veritas.view.SelectionStep;
import veritas.view.ViewSet;
import veritas.view.ViewSpecification;
import veritas.view.projection.ViewProjector;
import veritas.view.style.Theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Compiles {@code views} and {@code view} declarations, validates cross-references, and projects
 * a {@link ViewSet} against the compiled {@link Model}.
 */
final class ViewCompiler {

    private ViewCompiler() {
    }

    static void compileViewsBlock(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            VeritasParser.ViewsDeclarationContext viewsContext
    ) {
        for (VeritasParser.ViewsStatementContext statement : viewsContext.viewsStatement()) {
            compileViewsStatement(pipeline, context, sourceName, statement);
        }
    }

    private static void compileViewsStatement(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            VeritasParser.ViewsStatementContext statement
    ) {
        if (statement.importStatement() != null) {
            pipeline.handleImport(context, sourceName, statement.importStatement());
        } else if (statement.themeDeclaration() != null) {
            ThemeCompiler.compileThemeDeclaration(context, sourceName, statement.themeDeclaration());
        } else if (statement.stylesDeclaration() != null) {
            ThemeCompiler.compileStylesDeclaration(context, sourceName, statement.stylesDeclaration());
        } else if (statement.viewDeclaration() != null) {
            compileView(context, sourceName, statement.viewDeclaration());
        } else if (statement.propertyStatement() != null
                && statement.propertyStatement().propertyAssignment() != null) {
            compileViewsProperty(context, sourceName, statement.propertyStatement().propertyAssignment());
        }
    }

    private static void compileViewsProperty(
            CompilationContext context,
            String sourceName,
            VeritasParser.PropertyAssignmentContext propertyAssignment
    ) {
        String key = propertyAssignment.key.getText();
        Object value = SyntaxUtilities.parseValue(propertyAssignment.value);
        if ("defaultTheme".equals(key) && value != null) {
            context.defaultThemeName = value.toString();
            context.symbols.addReference(
                    SymbolKind.THEME,
                    context.defaultThemeName,
                    SyntaxUtilities.spanOf(sourceName, propertyAssignment.value)
            );
        }
    }

    private static void compileView(
            CompilationContext context,
            String sourceName,
            VeritasParser.ViewDeclarationContext viewContext
    ) {
        if (viewContext.key == null) {
            return;
        }
        String viewKey = viewContext.key.getText();
        String title = viewContext.title != null ? SyntaxUtilities.unquote(viewContext.title.getText()) : viewKey;
        ViewState state = new ViewState(viewKey, title);
        context.symbols.addDeclaration(
                SymbolKind.VIEW,
                viewKey,
                "View '" + title + "'",
                SyntaxUtilities.spanOf(sourceName, viewContext.key)
        );

        for (VeritasParser.ViewStatementContext viewStatement : viewContext.viewStatement()) {
            compileViewStatement(context, sourceName, viewStatement, state);
        }
        if (state.hasLayoutConfiguration) {
            state.viewBuilder.layout(state.layoutBuilder.build());
        }
        context.pendingViews.add(state.toPendingView());
    }

    private static void compileViewStatement(
            CompilationContext context,
            String sourceName,
            VeritasParser.ViewStatementContext viewStatement,
            ViewState state
    ) {
        if (viewStatement.descriptionStatement() != null) {
            applyViewDescription(viewStatement.descriptionStatement(), state.viewBuilder);
        } else if (viewStatement.includeStatement() != null) {
            compileInclude(context, sourceName, viewStatement.includeStatement(), state);
        } else if (viewStatement.excludeStatement() != null) {
            compileExclude(context, sourceName, viewStatement.excludeStatement(), state);
        } else if (viewStatement.scopeStatement() != null) {
            compileScope(context, sourceName, viewStatement.scopeStatement(), state);
        } else if (viewStatement.neighborsStatement() != null) {
            compileNeighbors(viewStatement.neighborsStatement(), state.viewBuilder);
        } else if (viewStatement.edgesFilterStatement() != null) {
            compileEdgesFilter(context, sourceName, viewStatement.edgesFilterStatement(), state.viewBuilder);
        } else if (viewStatement.nodeStyleStatement() != null) {
            state.viewBuilder.nodeStyleRule(
                    ThemeCompiler.buildNodeStyleRule(context, sourceName, viewStatement.nodeStyleStatement()));
        } else if (viewStatement.edgeStyleStatement() != null) {
            state.viewBuilder.edgeStyleRule(
                    ThemeCompiler.buildEdgeStyleRule(context, sourceName, viewStatement.edgeStyleStatement()));
        } else if (viewStatement.propertyStatement() != null
                && viewStatement.propertyStatement().propertyAssignment() != null) {
            compileViewProperty(
                    context, sourceName, viewStatement.propertyStatement().propertyAssignment(), state);
        }
    }

    private static void applyViewDescription(
            VeritasParser.DescriptionStatementContext descriptionStatement,
            ViewSpecification.Builder viewBuilder
    ) {
        if (descriptionStatement.STRING() != null) {
            viewBuilder.description(SyntaxUtilities.unquote(descriptionStatement.STRING().getText()));
        }
    }

    private static void compileInclude(
            CompilationContext context,
            String sourceName,
            VeritasParser.IncludeStatementContext includeStatement,
            ViewState state
    ) {
        if (includeStatement.ASTERISK() != null) {
            state.viewBuilder.selectionStep(new SelectionStep.IncludeAll());
        } else if (!includeStatement.selectorExpression().isEmpty()) {
            state.viewBuilder.selectionStep(new SelectionStep.IncludePredicate(
                    SelectorCompiler.compileElementPredicate(
                            context, sourceName, includeStatement.selectorExpression())));
        } else {
            Set<String> ids = collectReferencedIds(
                    context, sourceName, includeStatement.softIdentifier(), state.elementReferences);
            state.viewBuilder.selectionStep(new SelectionStep.IncludePredicate(element -> ids.contains(element.id())));
        }
    }

    private static void compileExclude(
            CompilationContext context,
            String sourceName,
            VeritasParser.ExcludeStatementContext excludeStatement,
            ViewState state
    ) {
        if (!excludeStatement.selectorExpression().isEmpty()) {
            state.viewBuilder.selectionStep(new SelectionStep.ExcludePredicate(
                    SelectorCompiler.compileElementPredicate(
                            context, sourceName, excludeStatement.selectorExpression())));
        } else {
            Set<String> ids = collectReferencedIds(
                    context, sourceName, excludeStatement.softIdentifier(), state.elementReferences);
            state.viewBuilder.selectionStep(new SelectionStep.ExcludePredicate(element -> ids.contains(element.id())));
        }
    }

    private static void compileScope(
            CompilationContext context,
            String sourceName,
            VeritasParser.ScopeStatementContext scopeStatement,
            ViewState state
    ) {
        if (scopeStatement.target == null) {
            return;
        }
        String targetId = scopeStatement.target.getText();
        SourceSpan span = SyntaxUtilities.spanOf(sourceName, scopeStatement.target);
        int depth = scopeStatement.depthValue != null
                ? Integer.parseInt(scopeStatement.depthValue.getText()) : 1;
        context.symbols.addReference(SymbolKind.ELEMENT, targetId, span);
        state.elementReferences.add(new PendingView.ElementReference(targetId, span));
        state.viewBuilder.selectionStep(new SelectionStep.Scope(targetId, depth));
    }

    private static void compileNeighbors(
            VeritasParser.NeighborsStatementContext neighborsStatement,
            ViewSpecification.Builder viewBuilder
    ) {
        int depth = neighborsStatement.depthValue != null
                ? Integer.parseInt(neighborsStatement.depthValue.getText()) : 1;
        viewBuilder.selectionStep(new SelectionStep.IncludeNeighbors(depth));
    }

    private static void compileEdgesFilter(
            CompilationContext context,
            String sourceName,
            VeritasParser.EdgesFilterStatementContext edgesFilterStatement,
            ViewSpecification.Builder viewBuilder
    ) {
        viewBuilder.edgeFilter(SelectorCompiler.compileEdgePredicate(
                context, sourceName, edgesFilterStatement.selectorExpression()));
    }

    private static void compileViewProperty(
            CompilationContext context,
            String sourceName,
            VeritasParser.PropertyAssignmentContext propertyAssignment,
            ViewState state
    ) {
        String key = propertyAssignment.key.getText();
        Object value = SyntaxUtilities.parseValue(propertyAssignment.value);
        SourceSpan valueSpan = SyntaxUtilities.spanOf(sourceName, propertyAssignment.value);
        switch (key) {
            case "direction", "rankSpacing", "nodeSpacing", "clusterPadding", "algorithm", "edgeRouting" ->
                    applyLayoutProperty(context, state, key, value, valueSpan);
            case "animateEdges" -> state.viewBuilder.animateEdges(Boolean.TRUE.equals(value));
            case "includeAncestors" -> state.viewBuilder.includeAncestors(Boolean.TRUE.equals(value));
            case "collapseClusters" -> state.viewBuilder.collapseClusters(Boolean.TRUE.equals(value));
            case "impliedRelationships" -> state.viewBuilder.impliedRelationships(Boolean.TRUE.equals(value));
            case "viewer" -> applyViewerProperty(context, state, value, valueSpan);
            case "theme" -> applyThemeProperty(context, state, value, valueSpan);
            default -> state.viewBuilder.extension(key, value);
        }
    }

    private static void applyLayoutProperty(
            CompilationContext context,
            ViewState state,
            String key,
            Object value,
            SourceSpan valueSpan
    ) {
        state.hasLayoutConfiguration = true;
        switch (key) {
            case "direction" -> applyDirectionProperty(context, state, value, valueSpan);
            case "rankSpacing" -> {
                if (value instanceof Number number) {
                    state.layoutBuilder.rankSpacing(number.intValue());
                }
            }
            case "nodeSpacing" -> {
                if (value instanceof Number number) {
                    state.layoutBuilder.nodeSpacing(number.intValue());
                }
            }
            case "clusterPadding" -> {
                if (value instanceof Number number) {
                    state.layoutBuilder.clusterPadding(number.intValue());
                }
            }
            case "algorithm", "edgeRouting" -> {
                if (value != null) {
                    state.layoutBuilder.hint(key, value.toString());
                }
            }
            default -> {
            }
        }
    }

    private static void applyDirectionProperty(
            CompilationContext context,
            ViewState state,
            Object value,
            SourceSpan valueSpan
    ) {
        try {
            state.layoutBuilder.direction(LayoutConfiguration.Direction.parse(String.valueOf(value)));
        } catch (IllegalArgumentException exception) {
            context.diagnostics.add(ValidationIssue.error(
                    "INVALID_DIRECTION", exception.getMessage(), state.viewKey, valueSpan));
        }
    }

    private static void applyViewerProperty(
            CompilationContext context,
            ViewState state,
            Object value,
            SourceSpan valueSpan
    ) {
        String viewerName = String.valueOf(value);
        if (!context.registeredViewers.contains(viewerName.toLowerCase(Locale.ROOT))) {
            context.reportUnknownViewer(viewerName, state.viewKey, valueSpan);
        }
        state.viewBuilder.viewer(viewerName);
    }

    private static void applyThemeProperty(
            CompilationContext context,
            ViewState state,
            Object value,
            SourceSpan valueSpan
    ) {
        String themeReference = String.valueOf(value);
        state.themeReference = themeReference;
        state.themeReferenceSpan = valueSpan;
        context.symbols.addReference(SymbolKind.THEME, themeReference, valueSpan);
        state.viewBuilder.themeName(themeReference);
    }

    private static Set<String> collectReferencedIds(
            CompilationContext context,
            String sourceName,
            List<VeritasParser.SoftIdentifierContext> identifierNodes,
            List<PendingView.ElementReference> elementReferences
    ) {
        Set<String> ids = new LinkedHashSet<>();
        for (VeritasParser.SoftIdentifierContext identifierContext : identifierNodes) {
            String targetId = identifierContext.getText();
            ids.add(targetId);
            SourceSpan span = SyntaxUtilities.spanOf(sourceName, identifierContext);
            context.symbols.addReference(SymbolKind.ELEMENT, targetId, span);
            elementReferences.add(new PendingView.ElementReference(targetId, span));
        }
        return ids;
    }

    static ViewSet resolveViews(CompilationContext context, Model resolvedModel) {
        if (context.pendingViews.isEmpty()) {
            return null;
        }
        Map<String, Theme> themes = buildThemes(context);
        Map<String, ResolvedView> projected = new LinkedHashMap<>();
        ViewProjector projector = new ViewProjector();

        for (PendingView pendingView : context.pendingViews) {
            resolveSingleView(context, resolvedModel, themes, projector, pendingView, projected);
        }
        return resolvedModel != null ? new ViewSet(resolvedModel, themes, projected) : null;
    }

    private static Map<String, Theme> buildThemes(CompilationContext context) {
        Map<String, Theme> themes = new LinkedHashMap<>();
        context.themeBuilders.forEach((key, themeBuilder) -> themes.put(key, themeBuilder.build()));
        return themes;
    }

    private static void resolveSingleView(
            CompilationContext context,
            Model resolvedModel,
            Map<String, Theme> themes,
            ViewProjector projector,
            PendingView pendingView,
            Map<String, ResolvedView> projected
    ) {
        validateThemeReference(context, themes, pendingView);
        if (resolvedModel == null || !areElementReferencesValid(context, resolvedModel, pendingView)) {
            return;
        }
        ViewSpecification specification = pendingView.specificationBuilder().build();
        ResolvedView resolvedView =
                projector.project(resolvedModel, specification, themes, context.defaultThemeName, List.of());
        projected.put(resolvedView.key(), resolvedView);
    }

    private static void validateThemeReference(
            CompilationContext context,
            Map<String, Theme> themes,
            PendingView pendingView
    ) {
        if (pendingView.themeReference() != null && !themes.containsKey(pendingView.themeReference())) {
            context.reportUnknownTheme(pendingView.themeReference(), pendingView.themeReferenceSpan());
        }
    }

    private static boolean areElementReferencesValid(
            CompilationContext context,
            Model resolvedModel,
            PendingView pendingView
    ) {
        boolean allValid = true;
        for (PendingView.ElementReference reference : pendingView.elementReferences()) {
            if (resolvedModel.findElement(reference.id()).isEmpty()) {
                allValid = false;
                context.reportUnknownElementReference(
                        reference.id(), reference.span(), resolvedModel.elementsById().keySet());
            }
        }
        return allValid;
    }

    private static final class ViewState {
        final String viewKey;
        final ViewSpecification.Builder viewBuilder;
        final LayoutConfiguration.Builder layoutBuilder = LayoutConfiguration.builder();
        final List<PendingView.ElementReference> elementReferences = new ArrayList<>();
        boolean hasLayoutConfiguration;
        String themeReference;
        SourceSpan themeReferenceSpan;

        ViewState(String viewKey, String title) {
            this.viewKey = viewKey;
            this.viewBuilder = ViewSpecification.builder(viewKey).title(title);
        }

        PendingView toPendingView() {
            return new PendingView(viewBuilder, elementReferences, themeReference, themeReferenceSpan);
        }
    }
}
