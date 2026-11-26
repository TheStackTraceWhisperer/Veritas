package veritas.antlr.compiler;

import veritas.antlr.generated.VeritasParser;
import veritas.antlr.symbol.SymbolKind;
import veritas.view.style.CanvasStyle;
import veritas.view.style.EdgeStyle;
import veritas.view.style.EdgeStyleRule;
import veritas.view.style.Style;
import veritas.view.style.StyleRule;
import veritas.view.style.Theme;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Compiles {@code theme}, {@code styles}, {@code canvas}, {@code node}, and {@code edge} styling
 * blocks into {@link Theme}s and {@link StyleRule}/{@link EdgeStyleRule} instances.
 */
final class ThemeCompiler {

    private ThemeCompiler() {
    }

    static void compileThemeDeclaration(
            CompilationContext context,
            String sourceName,
            VeritasParser.ThemeDeclarationContext themeDeclaration
    ) {
        String themeName = resolveThemeName(context, sourceName, themeDeclaration);
        Theme.Builder themeBuilder = context.themeBuilders.computeIfAbsent(themeName, Theme::builder);
        compileThemeStatements(context, sourceName, themeDeclaration.themeStatement(), themeBuilder);
    }

    static void compileStylesDeclaration(
            CompilationContext context,
            String sourceName,
            VeritasParser.StylesDeclarationContext stylesDeclaration
    ) {
        Theme.Builder themeBuilder = context.themeBuilders.computeIfAbsent("default", Theme::builder);
        compileThemeStatements(context, sourceName, stylesDeclaration.themeStatement(), themeBuilder);
    }

    static StyleRule buildNodeStyleRule(
            CompilationContext context,
            String sourceName,
            VeritasParser.NodeStyleStatementContext styleContext
    ) {
        int specificity = SelectorCompiler.specificity(styleContext.selectorExpression());
        Predicate<veritas.model.Element> predicate =
                SelectorCompiler.compileElementPredicate(context, sourceName, styleContext.selectorExpression());
        Style.Builder styleBuilder = Style.builder();
        applyNodeStyleStatements(styleContext, styleBuilder);
        return new StyleRule(specificity, predicate, styleBuilder.build());
    }

    static EdgeStyleRule buildEdgeStyleRule(
            CompilationContext context,
            String sourceName,
            VeritasParser.EdgeStyleStatementContext styleContext
    ) {
        int specificity = SelectorCompiler.specificity(styleContext.selectorExpression());
        Predicate<veritas.model.Relationship> predicate =
                SelectorCompiler.compileEdgePredicate(context, sourceName, styleContext.selectorExpression());
        EdgeStyle.Builder edgeStyleBuilder = EdgeStyle.builder();
        applyEdgeStyleStatements(styleContext, edgeStyleBuilder);
        return new EdgeStyleRule(specificity, predicate, edgeStyleBuilder.build());
    }

    private static String resolveThemeName(
            CompilationContext context,
            String sourceName,
            VeritasParser.ThemeDeclarationContext themeDeclaration
    ) {
        if (themeDeclaration.name == null) {
            return "default";
        }
        String themeName = themeDeclaration.name.getText();
        context.symbols.addDeclaration(
                SymbolKind.THEME,
                themeName,
                "Theme '" + themeName + "'",
                SyntaxUtilities.spanOf(sourceName, themeDeclaration.name)
        );
        return themeName;
    }

    private static void compileThemeStatements(
            CompilationContext context,
            String sourceName,
            List<VeritasParser.ThemeStatementContext> statements,
            Theme.Builder themeBuilder
    ) {
        for (VeritasParser.ThemeStatementContext themeStatement : statements) {
            compileThemeStatement(context, sourceName, themeStatement, themeBuilder);
        }
    }

    private static void compileThemeStatement(
            CompilationContext context,
            String sourceName,
            VeritasParser.ThemeStatementContext themeStatement,
            Theme.Builder themeBuilder
    ) {
        if (themeStatement.canvasStatement() != null) {
            themeBuilder.canvas(compileCanvasStyle(themeStatement.canvasStatement()));
        } else if (themeStatement.nodeStyleStatement() != null) {
            themeBuilder.nodeRule(buildNodeStyleRule(context, sourceName, themeStatement.nodeStyleStatement()));
        } else if (themeStatement.edgeStyleStatement() != null) {
            themeBuilder.edgeRule(buildEdgeStyleRule(context, sourceName, themeStatement.edgeStyleStatement()));
        }
    }

    private static CanvasStyle compileCanvasStyle(VeritasParser.CanvasStatementContext canvasStatement) {
        CanvasStyle.Builder canvasBuilder = CanvasStyle.builder();
        for (VeritasParser.PropertyAssignmentContext assignment : collectCanvasAssignments(canvasStatement)) {
            applyCanvasAssignment(canvasBuilder, assignment);
        }
        return canvasBuilder.build();
    }

    private static List<VeritasParser.PropertyAssignmentContext> collectCanvasAssignments(
            VeritasParser.CanvasStatementContext canvasStatement
    ) {
        List<VeritasParser.PropertyAssignmentContext> assignments =
                new ArrayList<>(canvasStatement.propertyAssignment());
        for (VeritasParser.PropertyStatementContext propertyStatement : canvasStatement.propertyStatement()) {
            if (propertyStatement.propertyAssignment() != null) {
                assignments.add(propertyStatement.propertyAssignment());
            }
        }
        return assignments;
    }

    private static void applyCanvasAssignment(
            CanvasStyle.Builder canvasBuilder,
            VeritasParser.PropertyAssignmentContext propertyAssignment
    ) {
        String key = propertyAssignment.key.getText();
        Object value = SyntaxUtilities.parseValue(propertyAssignment.value);
        if ("background".equals(key) && value != null) {
            canvasBuilder.background(value.toString());
        } else if ("font".equals(key) && value != null) {
            canvasBuilder.font(value.toString());
        } else {
            canvasBuilder.extra(key, value);
        }
    }

    private static void applyNodeStyleStatements(
            VeritasParser.NodeStyleStatementContext styleContext,
            Style.Builder styleBuilder
    ) {
        for (VeritasParser.PropertyStatementContext propertyStatement : styleContext.propertyStatement()) {
            VeritasParser.PropertyAssignmentContext assignment = propertyStatement.propertyAssignment();
            if (assignment != null) {
                SyntaxUtilities.applyNodeStyleProperty(
                        assignment.key.getText(),
                        SyntaxUtilities.parseValue(assignment.value),
                        styleBuilder
                );
            }
        }
    }

    private static void applyEdgeStyleStatements(
            VeritasParser.EdgeStyleStatementContext styleContext,
            EdgeStyle.Builder edgeStyleBuilder
    ) {
        for (VeritasParser.PropertyStatementContext propertyStatement : styleContext.propertyStatement()) {
            VeritasParser.PropertyAssignmentContext assignment = propertyStatement.propertyAssignment();
            if (assignment != null) {
                SyntaxUtilities.applyEdgeStyleProperty(
                        assignment.key.getText(),
                        SyntaxUtilities.parseValue(assignment.value),
                        edgeStyleBuilder
                );
            }
        }
    }
}
