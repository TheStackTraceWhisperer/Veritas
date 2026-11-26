package grrrrreat.antlr.compiler;

import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.view.style.CanvasStyle;
import grrrrreat.view.style.EdgeStyle;
import grrrrreat.view.style.EdgeStyleRule;
import grrrrreat.view.style.Style;
import grrrrreat.view.style.StyleRule;
import grrrrreat.view.style.Theme;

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
            GrrrrreatParser.ThemeDeclarationContext themeDeclaration
    ) {
        String themeName = resolveThemeName(context, sourceName, themeDeclaration);
        Theme.Builder themeBuilder = context.themeBuilders.computeIfAbsent(themeName, Theme::builder);
        compileThemeStatements(context, sourceName, themeDeclaration.themeStatement(), themeBuilder);
    }

    static void compileStylesDeclaration(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.StylesDeclarationContext stylesDeclaration
    ) {
        Theme.Builder themeBuilder = context.themeBuilders.computeIfAbsent("default", Theme::builder);
        compileThemeStatements(context, sourceName, stylesDeclaration.themeStatement(), themeBuilder);
    }

    static StyleRule buildNodeStyleRule(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.NodeStyleStatementContext styleContext
    ) {
        int specificity = SelectorCompiler.specificity(styleContext.selectorExpression());
        Predicate<grrrrreat.model.Element> predicate =
                SelectorCompiler.compileElementPredicate(context, sourceName, styleContext.selectorExpression());
        Style.Builder styleBuilder = Style.builder();
        applyNodeStyleStatements(styleContext, styleBuilder);
        return new StyleRule(specificity, predicate, styleBuilder.build());
    }

    static EdgeStyleRule buildEdgeStyleRule(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.EdgeStyleStatementContext styleContext
    ) {
        int specificity = SelectorCompiler.specificity(styleContext.selectorExpression());
        Predicate<grrrrreat.model.Relationship> predicate =
                SelectorCompiler.compileEdgePredicate(context, sourceName, styleContext.selectorExpression());
        EdgeStyle.Builder edgeStyleBuilder = EdgeStyle.builder();
        applyEdgeStyleStatements(styleContext, edgeStyleBuilder);
        return new EdgeStyleRule(specificity, predicate, edgeStyleBuilder.build());
    }

    private static String resolveThemeName(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ThemeDeclarationContext themeDeclaration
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
            List<GrrrrreatParser.ThemeStatementContext> statements,
            Theme.Builder themeBuilder
    ) {
        for (GrrrrreatParser.ThemeStatementContext themeStatement : statements) {
            compileThemeStatement(context, sourceName, themeStatement, themeBuilder);
        }
    }

    private static void compileThemeStatement(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ThemeStatementContext themeStatement,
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

    private static CanvasStyle compileCanvasStyle(GrrrrreatParser.CanvasStatementContext canvasStatement) {
        CanvasStyle.Builder canvasBuilder = CanvasStyle.builder();
        for (GrrrrreatParser.PropertyAssignmentContext assignment : collectCanvasAssignments(canvasStatement)) {
            applyCanvasAssignment(canvasBuilder, assignment);
        }
        return canvasBuilder.build();
    }

    private static List<GrrrrreatParser.PropertyAssignmentContext> collectCanvasAssignments(
            GrrrrreatParser.CanvasStatementContext canvasStatement
    ) {
        List<GrrrrreatParser.PropertyAssignmentContext> assignments =
                new ArrayList<>(canvasStatement.propertyAssignment());
        for (GrrrrreatParser.PropertyStatementContext propertyStatement : canvasStatement.propertyStatement()) {
            if (propertyStatement.propertyAssignment() != null) {
                assignments.add(propertyStatement.propertyAssignment());
            }
        }
        return assignments;
    }

    private static void applyCanvasAssignment(
            CanvasStyle.Builder canvasBuilder,
            GrrrrreatParser.PropertyAssignmentContext propertyAssignment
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
            GrrrrreatParser.NodeStyleStatementContext styleContext,
            Style.Builder styleBuilder
    ) {
        for (GrrrrreatParser.PropertyStatementContext propertyStatement : styleContext.propertyStatement()) {
            GrrrrreatParser.PropertyAssignmentContext assignment = propertyStatement.propertyAssignment();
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
            GrrrrreatParser.EdgeStyleStatementContext styleContext,
            EdgeStyle.Builder edgeStyleBuilder
    ) {
        for (GrrrrreatParser.PropertyStatementContext propertyStatement : styleContext.propertyStatement()) {
            GrrrrreatParser.PropertyAssignmentContext assignment = propertyStatement.propertyAssignment();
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
