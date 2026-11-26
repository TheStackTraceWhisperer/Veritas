package veritas.antlr.compiler;

import veritas.antlr.generated.VeritasParser;
import veritas.antlr.symbol.SymbolKind;
import veritas.model.validation.SourceSpan;
import veritas.model.vocabulary.ElementKind;
import veritas.model.vocabulary.RelationKind;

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
            VeritasParser.VocabularyDeclarationContext vocabularyContext
    ) {
        if (vocabularyContext.softIdentifier() != null) {
            context.vocabularyName = vocabularyContext.softIdentifier().getText();
        }
        for (VeritasParser.VocabularyStatementContext statement : vocabularyContext.vocabularyStatement()) {
            compileVocabularyStatement(pipeline, context, sourceName, statement);
        }
    }

    private static void compileVocabularyStatement(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            VeritasParser.VocabularyStatementContext statement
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
            VeritasParser.KindDeclarationContext kindContext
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
        for (VeritasParser.KindBodyStatementContext body : kindContext.kindBodyStatement()) {
            applyKindBodyStatement(kindBuilder, body);
        }
        ElementKind elementKind = kindBuilder.build();
        context.elementKinds.merge(name, elementKind, ElementKind::merge);
        context.symbols.addDeclaration(SymbolKind.ELEMENT_KIND, name, formatElementKindDetail(elementKind), span);
    }

    private static void applyKindBodyStatement(
            ElementKind.Builder kindBuilder,
            VeritasParser.KindBodyStatementContext body
    ) {
        if (body.ALLOWS() != null) {
            for (VeritasParser.SoftIdentifierContext allowed : body.softIdentifier()) {
                kindBuilder.allowedChild(allowed.getText());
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
            VeritasParser.RelationDeclarationContext relationContext
    ) {
        if (relationContext.softIdentifier() == null) {
            return;
        }
        String name = relationContext.softIdentifier().getText();
        SourceSpan span = SyntaxUtilities.spanOf(sourceName, relationContext.softIdentifier());
        RelationKind.Builder relationBuilder = RelationKind.builder(name);
        if (relationContext.tagList() != null) {
            relationBuilder.defaultTags(SyntaxUtilities.extractTagList(relationContext.tagList()));
        }
        for (VeritasParser.RelationBodyStatementContext body : relationContext.relationBodyStatement()) {
            applyRelationBodyStatement(relationBuilder, body);
        }
        RelationKind relationKind = relationBuilder.build();
        context.relationKinds.merge(name, relationKind, RelationKind::merge);
        context.symbols.addDeclaration(SymbolKind.RELATION_KIND, name, "RelationKind '" + name + "'", span);
    }

    private static void applyRelationBodyStatement(
            RelationKind.Builder relationBuilder,
            VeritasParser.RelationBodyStatementContext body
    ) {
        if (body.TAGS() != null && body.tagValues() != null) {
            relationBuilder.defaultTags(SyntaxUtilities.extractTagValues(body.tagValues()));
        } else if (body.propertyStatement() != null) {
            SyntaxUtilities.applyProperty(
                    body.propertyStatement().propertyAssignment(), relationBuilder::defaultProperty);
        }
    }
}
