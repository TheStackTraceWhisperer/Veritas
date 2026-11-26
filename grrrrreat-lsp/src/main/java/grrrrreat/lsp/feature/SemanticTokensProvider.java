package grrrrreat.lsp.feature;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.generated.GrrrrreatLexer;
import grrrrreat.antlr.symbol.SymbolDeclaration;
import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.antlr.symbol.SymbolReference;
import grrrrreat.model.validation.SourceSpan;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;
import org.eclipse.lsp4j.SemanticTokens;
import org.eclipse.lsp4j.SemanticTokensLegend;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Produces compiler-backed LSP semantic highlighting tokens from {@link GrrrrreatLexer} and
 * {@link grrrrreat.antlr.symbol.SymbolTable} declarations and references.
 */
public final class SemanticTokensProvider {

    public static final int TOKEN_KEYWORD = 0;
    public static final int TOKEN_TYPE = 1;
    public static final int TOKEN_FUNCTION = 2;
    public static final int TOKEN_VARIABLE = 3;
    public static final int TOKEN_NAMESPACE = 4;
    public static final int TOKEN_CLASS = 5;
    public static final int TOKEN_PROPERTY = 6;
    public static final int TOKEN_STRING = 7;
    public static final int TOKEN_NUMBER = 8;
    public static final int TOKEN_OPERATOR = 9;
    public static final int TOKEN_COMMENT = 10;

    public static final int MODIFIER_DECLARATION = 1;
    public static final int MODIFIER_DEFAULT_LIBRARY = 2;

    private static final List<String> TOKEN_TYPES = List.of(
            "keyword",
            "type",
            "function",
            "variable",
            "namespace",
            "class",
            "property",
            "string",
            "number",
            "operator",
            "comment"
    );

    private static final List<String> TOKEN_MODIFIERS = List.of("declaration", "defaultLibrary");

    private static final Set<Integer> STRUCTURAL_KEYWORD_TOKENS = Set.of(
            GrrrrreatLexer.MODEL,
            GrrrrreatLexer.VOCABULARY_KEYWORD,
            GrrrrreatLexer.VIEWS,
            GrrrrreatLexer.VIEW,
            GrrrrreatLexer.THEME,
            GrrrrreatLexer.STYLES,
            GrrrrreatLexer.KIND,
            GrrrrreatLexer.RELATION,
            GrrrrreatLexer.ALLOWS,
            GrrrrreatLexer.INCLUDE,
            GrrrrreatLexer.EXCLUDE,
            GrrrrreatLexer.SCOPE,
            GrrrrreatLexer.NEIGHBORS,
            GrrrrreatLexer.NODE,
            GrrrrreatLexer.EDGE,
            GrrrrreatLexer.EDGES,
            GrrrrreatLexer.IMPORT,
            GrrrrreatLexer.CANVAS,
            GrrrrreatLexer.TAGS,
            GrrrrreatLexer.DESCRIPTION,
            GrrrrreatLexer.DIRECTED,
            GrrrrreatLexer.UNDIRECTED,
            GrrrrreatLexer.TRUE,
            GrrrrreatLexer.FALSE,
            GrrrrreatLexer.NULL
    );

    private static final Set<Integer> OPERATOR_TOKENS = Set.of(
            GrrrrreatLexer.BIDIRECTIONAL_ARROW,
            GrrrrreatLexer.RIGHT_ARROW,
            GrrrrreatLexer.LEFT_ARROW,
            GrrrrreatLexer.UNDIRECTED_LINE,
            GrrrrreatLexer.EQUALS,
            GrrrrreatLexer.COLON,
            GrrrrreatLexer.ASTERISK
    );

    private SemanticTokensProvider() {
    }

    public static SemanticTokensLegend legend() {
        return new SemanticTokensLegend(TOKEN_TYPES, TOKEN_MODIFIERS);
    }

    public static SemanticTokens provide(String text, DocumentAnalysis analysis, String uri) {
        if (text == null || text.isEmpty()) {
            return new SemanticTokens(List.of());
        }
        Map<String, TokenClassification> semanticSymbols = collectSemanticSymbols(analysis, uri);
        List<? extends Token> lexedTokens = tokenizeSilently(text);
        List<RawSemanticToken> expanded = collectRawTokens(lexedTokens, semanticSymbols);
        return new SemanticTokens(deltaEncode(expanded));
    }

    private static Map<String, TokenClassification> collectSemanticSymbols(DocumentAnalysis analysis, String uri) {
        Map<String, TokenClassification> map = new HashMap<>();
        if (analysis == null) {
            return map;
        }
        for (SymbolReference reference : analysis.symbols().allReferences()) {
            recordSymbol(map, reference.span(), uri, tokenTypeFor(reference.kind()), 0);
        }
        for (SymbolDeclaration declaration : analysis.symbols().allDeclarations()) {
            recordSymbol(map, declaration.span(), uri, tokenTypeFor(declaration.kind()), MODIFIER_DECLARATION);
        }
        return map;
    }

    private static void recordSymbol(
            Map<String, TokenClassification> map,
            SourceSpan span,
            String uri,
            int tokenType,
            int modifiers
    ) {
        if (span == null || !Objects.equals(uri, span.sourceName())) {
            return;
        }
        String key = span.startLine() + ":" + span.startColumn();
        if (modifiers != 0) {
            map.put(key, new TokenClassification(tokenType, modifiers));
        } else {
            map.putIfAbsent(key, new TokenClassification(tokenType, 0));
        }
    }

    private static int tokenTypeFor(SymbolKind kind) {
        return switch (kind) {
            case ELEMENT_KIND -> TOKEN_TYPE;
            case RELATION_KIND -> TOKEN_FUNCTION;
            case ELEMENT -> TOKEN_VARIABLE;
            case VIEW -> TOKEN_CLASS;
            case THEME -> TOKEN_NAMESPACE;
        };
    }

    private static List<? extends Token> tokenizeSilently(String text) {
        GrrrrreatLexer lexer = new GrrrrreatLexer(CharStreams.fromString(text));
        lexer.removeErrorListeners();
        return lexer.getAllTokens();
    }

    private static List<RawSemanticToken> collectRawTokens(
            List<? extends Token> lexedTokens,
            Map<String, TokenClassification> semanticSymbols
    ) {
        List<RawSemanticToken> result = new ArrayList<>();
        for (int index = 0; index < lexedTokens.size(); index++) {
            Token token = lexedTokens.get(index);
            if (token.getType() == Token.EOF || token.getText() == null) {
                continue;
            }
            TokenClassification classification = classifyToken(lexedTokens, index, token, semanticSymbols);
            if (classification != null) {
                appendExpandedToken(result, token, classification);
            }
        }
        result.sort(Comparator
                .comparingInt(RawSemanticToken::lineZeroBased)
                .thenComparingInt(RawSemanticToken::startCharacterZeroBased));
        return result;
    }

    private static TokenClassification classifyToken(
            List<? extends Token> lexedTokens,
            int index,
            Token token,
            Map<String, TokenClassification> semanticSymbols
    ) {
        String key = token.getLine() + ":" + (token.getCharPositionInLine() + 1);
        TokenClassification semantic = semanticSymbols.get(key);
        if (semantic != null) {
            return semantic;
        }
        int type = token.getType();
        if (type == GrrrrreatLexer.LINE_COMMENT || type == GrrrrreatLexer.BLOCK_COMMENT) {
            return new TokenClassification(TOKEN_COMMENT, 0);
        }
        if (type == GrrrrreatLexer.STRING) {
            return new TokenClassification(TOKEN_STRING, 0);
        }
        if (type == GrrrrreatLexer.NUMBER) {
            return new TokenClassification(TOKEN_NUMBER, 0);
        }
        if (OPERATOR_TOKENS.contains(type)) {
            return new TokenClassification(TOKEN_OPERATOR, 0);
        }
        if (type == GrrrrreatLexer.IDENTIFIER && isFollowedByEquals(lexedTokens, index)) {
            return new TokenClassification(TOKEN_PROPERTY, 0);
        }
        if (STRUCTURAL_KEYWORD_TOKENS.contains(type)) {
            return new TokenClassification(TOKEN_KEYWORD, 0);
        }
        return null;
    }

    private static boolean isFollowedByEquals(List<? extends Token> lexedTokens, int index) {
        for (int nextIndex = index + 1; nextIndex < lexedTokens.size(); nextIndex++) {
            Token candidate = lexedTokens.get(nextIndex);
            if (candidate.getChannel() == Token.HIDDEN_CHANNEL) {
                continue;
            }
            return candidate.getType() == GrrrrreatLexer.EQUALS;
        }
        return false;
    }

    private static void appendExpandedToken(
            List<RawSemanticToken> result,
            Token token,
            TokenClassification classification
    ) {
        String text = token.getText();
        int baseLine = Math.max(0, token.getLine() - 1);
        int baseColumn = Math.max(0, token.getCharPositionInLine());
        if (!text.contains("\n")) {
            result.add(new RawSemanticToken(
                    baseLine, baseColumn, text.length(), classification.tokenType(), classification.modifiers()));
            return;
        }
        String[] lines = text.split("\n", -1);
        for (int lineOffset = 0; lineOffset < lines.length; lineOffset++) {
            String segment = lines[lineOffset].endsWith("\r")
                    ? lines[lineOffset].substring(0, lines[lineOffset].length() - 1)
                    : lines[lineOffset];
            if (!segment.isEmpty()) {
                int startColumn = lineOffset == 0 ? baseColumn : 0;
                result.add(new RawSemanticToken(
                        baseLine + lineOffset,
                        startColumn,
                        segment.length(),
                        classification.tokenType(),
                        classification.modifiers()
                ));
            }
        }
    }

    private static List<Integer> deltaEncode(List<RawSemanticToken> tokens) {
        List<Integer> data = new ArrayList<>(tokens.size() * 5);
        int previousLine = 0;
        int previousColumn = 0;
        for (RawSemanticToken token : tokens) {
            int deltaLine = token.lineZeroBased() - previousLine;
            int deltaStartCharacter = deltaLine == 0
                    ? token.startCharacterZeroBased() - previousColumn
                    : token.startCharacterZeroBased();
            data.add(deltaLine);
            data.add(deltaStartCharacter);
            data.add(token.length());
            data.add(token.tokenType());
            data.add(token.modifiers());
            previousLine = token.lineZeroBased();
            previousColumn = token.startCharacterZeroBased();
        }
        return data;
    }

    private record TokenClassification(int tokenType, int modifiers) {
    }

    private record RawSemanticToken(
            int lineZeroBased,
            int startCharacterZeroBased,
            int length,
            int tokenType,
            int modifiers
    ) {
    }
}
