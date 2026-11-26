package grrrrreat.antlr.compiler;

import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.vocabulary.ElementKind;
import grrrrreat.model.vocabulary.RelationKind;

/**
 * Compiles {@code vocabulary}, {@code kind}, and {@code relation} declarations into {@link CompilationContext}.
 */
final class VocabularyCompiler {

    private VocabularyCompiler() {
    }

    static void compileVocabulary(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.VocabularyDeclarationContext vocabularyContext
    ) {
        if (vocabularyContext.softIdentifier() != null) {
            context.vocabularyName = vocabularyContext.softIdentifier().getText();
        }
        for (GrrrrreatParser.VocabularyStatementContext statement : vocabularyContext.vocabularyStatement()) {
            compileVocabularyStatement(pipeline, context, sourceName, statement);
        }
    }

    private static void compileVocabularyStatement(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.VocabularyStatementContext statement
    ) {
        if (statement.importStatement() != null) {
            pipeline.handleImport(context, sourceName, statement.importStatement());
        } else if (statement.kindDeclaration() != null) {
            compileKind(context, sourceName, statement.kindDeclaration());
        } else if (statement.relationDeclaration() != null) {
            compileRelation(context, sourceName, statement.relationDeclaration());
        }
    }

    private static void compileKind(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.KindDeclarationContext kindContext
    ) {
        if (kindContext.softIdentifier() == null) {
            return;
        }
        String name = kindContext.softIdentifier().getText();
        SourceSpan span = SyntaxUtilities.spanOf(sourceName, kindContext.softIdentifier());
        ElementKind.Builder kindBuilder = ElementKind.builder(name);
        if (kindContext.tagList() != null) {
            kindBuilder.defaultTags(SyntaxUtilities.extractTagList(kindContext.tagList()));
        }
        for (GrrrrreatParser.KindBodyStatementContext body : kindContext.kindBodyStatement()) {
            applyKindBodyStatement(kindBuilder, body);
        }
        ElementKind elementKind = kindBuilder.build();
        context.elementKinds.merge(name, elementKind, ElementKind::merge);
        context.symbols.addDeclaration(SymbolKind.ELEMENT_KIND, name, formatElementKindDetail(elementKind), span);
    }

    private static void applyKindBodyStatement(
            ElementKind.Builder kindBuilder,
            GrrrrreatParser.KindBodyStatementContext body
    ) {
        if (body.ALLOWS() != null) {
            for (GrrrrreatParser.SoftIdentifierContext allowed : body.softIdentifier()) {
                kindBuilder.allowChildren(allowed.getText());
            }
        } else if (body.TAGS() != null && body.tagValues() != null) {
            kindBuilder.defaultTags(SyntaxUtilities.extractTagValues(body.tagValues()));
        } else if (body.propertyStatement() != null) {
            SyntaxUtilities.applyProperty(body.propertyStatement().propertyAssignment(), kindBuilder::defaultProperty);
        }
    }

    private static String formatElementKindDetail(ElementKind elementKind) {
        if (elementKind.allowedChildren().isEmpty()) {
            return "ElementKind '" + elementKind.name() + "'";
        }
        return "ElementKind '" + elementKind.name() + "' (allows: "
                + String.join(", ", elementKind.allowedChildren()) + ")";
    }

    private static void compileRelation(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.RelationDeclarationContext relationContext
    ) {
        if (relationContext.softIdentifier() == null) {
            return;
        }
        String name = relationContext.softIdentifier().getText();
        SourceSpan span = SyntaxUtilities.spanOf(sourceName, relationContext.softIdentifier());
        RelationKind.Builder relationBuilder = RelationKind.builder(name);
        applyRelationDirection(relationBuilder, relationContext.UNDIRECTED() != null, relationContext.DIRECTED() != null);
        if (relationContext.tagList() != null) {
            relationBuilder.defaultTags(SyntaxUtilities.extractTagList(relationContext.tagList()));
        }
        for (GrrrrreatParser.RelationBodyStatementContext body : relationContext.relationBodyStatement()) {
            applyRelationBodyStatement(relationBuilder, body);
        }
        RelationKind relationKind = relationBuilder.build();
        context.relationKinds.merge(name, relationKind, RelationKind::merge);
        String detail = "RelationKind '" + name + "' (" + (relationKind.directed() ? "directed" : "undirected") + ")";
        context.symbols.addDeclaration(SymbolKind.RELATION_KIND, name, detail, span);
    }

    private static void applyRelationDirection(
            RelationKind.Builder relationBuilder,
            boolean undirected,
            boolean directed
    ) {
        if (undirected) {
            relationBuilder.directed(false);
        } else if (directed) {
            relationBuilder.directed(true);
        }
    }

    private static void applyRelationBodyStatement(
            RelationKind.Builder relationBuilder,
            GrrrrreatParser.RelationBodyStatementContext body
    ) {
        if (body.UNDIRECTED() != null || body.DIRECTED() != null) {
            applyRelationDirection(relationBuilder, body.UNDIRECTED() != null, body.DIRECTED() != null);
        } else if (body.TAGS() != null && body.tagValues() != null) {
            relationBuilder.defaultTags(SyntaxUtilities.extractTagValues(body.tagValues()));
        } else if (body.propertyStatement() != null) {
            SyntaxUtilities.applyProperty(
                    body.propertyStatement().propertyAssignment(), relationBuilder::defaultProperty);
        }
    }
}
