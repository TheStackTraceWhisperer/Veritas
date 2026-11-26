package grrrrreat.antlr.compiler;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.SourceResolver;
import grrrrreat.antlr.generated.GrrrrreatLexer;
import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.model.Model;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.Vocabulary;
import grrrrreat.view.ViewSet;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;

import java.util.Optional;
import java.util.Set;

/**
 * Internal ANTLR4 compilation pipeline orchestrating vocabulary, model, theme, and view resolution.
 */
public final class CompilationPipeline {

    private final Set<String> registeredViewers;

    public CompilationPipeline(Set<String> registeredViewers) {
        this.registeredViewers = registeredViewers == null || registeredViewers.isEmpty()
                ? Set.of("elk", "model")
                : Set.copyOf(registeredViewers);
    }

    public DocumentAnalysis analyze(
            String source,
            String sourceName,
            SourceResolver resolver,
            Model externalModel
    ) {
        CompilationContext context = new CompilationContext(
                sourceName,
                resolver != null ? resolver : SourceResolver.empty(),
                externalModel,
                registeredViewers
        );
        compileFile(context, sourceName, source == null ? "" : source, null);

        Vocabulary vocabulary = context.buildVocabulary();
        Model model = ModelCompiler.resolveModel(context, vocabulary);
        ViewSet viewSet = ViewCompiler.resolveViews(context, model);
        return new DocumentAnalysis(
                sourceName, model, viewSet, vocabulary, context.diagnostics, context.quickFixes, context.symbols);
    }

    void compileFile(CompilationContext context, String sourceName, String content, SourceSpan importSpan) {
        if (!context.visitedSources.add(sourceName)) {
            if (importSpan != null) {
                context.diagnostics.add(ValidationIssue.warning("CIRCULAR_IMPORT",
                        "Skipping circular import '" + sourceName + "'", sourceName, importSpan));
            }
            return;
        }
        GrrrrreatParser.DocumentContext document = parseDocument(context, sourceName, content);
        if (document == null) {
            return;
        }
        for (GrrrrreatParser.TopLevelStatementContext statement : document.topLevelStatement()) {
            compileTopLevelStatement(context, sourceName, statement);
        }
    }

    private GrrrrreatParser.DocumentContext parseDocument(
            CompilationContext context,
            String sourceName,
            String content
    ) {
        GrrrrreatLexer lexer = new GrrrrreatLexer(CharStreams.fromString(content, sourceName));
        GrrrrreatParser parser = new GrrrrreatParser(new CommonTokenStream(lexer));
        BaseErrorListener errorListener = createSyntaxErrorListener(context, sourceName);
        lexer.removeErrorListeners();
        lexer.addErrorListener(errorListener);
        parser.removeErrorListeners();
        parser.addErrorListener(errorListener);
        return parser.document();
    }

    private static BaseErrorListener createSyntaxErrorListener(CompilationContext context, String sourceName) {
        return new BaseErrorListener() {
            @Override
            public void syntaxError(
                    Recognizer<?, ?> recognizer,
                    Object offendingSymbol,
                    int line,
                    int charPositionInLine,
                    String message,
                    RecognitionException exception
            ) {
                SourceSpan span = (offendingSymbol instanceof Token token
                        && token.getType() != Token.EOF && token.getText() != null)
                        ? SyntaxUtilities.spanOfToken(sourceName, token)
                        : SourceSpan.point(sourceName, Math.max(1, line), Math.max(1, charPositionInLine + 1));
                context.diagnostics.add(ValidationIssue.error("SYNTAX_ERROR", message, null, span));
            }
        };
    }

    private void compileTopLevelStatement(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.TopLevelStatementContext statement
    ) {
        if (statement.importStatement() != null) {
            handleImport(context, sourceName, statement.importStatement());
        } else if (statement.vocabularyDeclaration() != null) {
            VocabularyCompiler.compileVocabulary(this, context, sourceName, statement.vocabularyDeclaration());
        } else if (statement.modelDeclaration() != null) {
            ModelCompiler.compileModelBlock(this, context, sourceName, statement.modelDeclaration());
        } else if (statement.viewsDeclaration() != null) {
            ViewCompiler.compileViewsBlock(this, context, sourceName, statement.viewsDeclaration());
        }
    }

    void handleImport(
            CompilationContext context,
            String fromSource,
            GrrrrreatParser.ImportStatementContext importContext
    ) {
        if (importContext.STRING() == null) {
            return;
        }
        String importPath = SyntaxUtilities.unquote(importContext.STRING().getText());
        SourceSpan span = SyntaxUtilities.spanOfToken(fromSource, importContext.STRING().getSymbol());
        Optional<SourceResolver.ResolvedSource> resolved = context.resolver.resolve(importPath, fromSource);
        if (resolved.isEmpty()) {
            context.diagnostics.add(ValidationIssue.error(
                    "IMPORT_NOT_FOUND", "Imported file not found: '" + importPath + "'", importPath, span));
            return;
        }
        SourceResolver.ResolvedSource resolvedSource = resolved.get();
        compileFile(context, resolvedSource.sourceName(), resolvedSource.content(), span);
    }
}
