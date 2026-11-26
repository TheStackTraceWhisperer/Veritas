package grrrrreat.antlr.compiler;

import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.view.style.EdgeStyle;
import grrrrreat.view.style.Style;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Pure syntax and parse-tree extraction utilities (spans, unquoting, values, tags, style properties).
 */
final class SyntaxUtilities {

    private SyntaxUtilities() {
    }

    static List<String> extractTagList(GrrrrreatParser.TagListContext context) {
        List<String> tags = new ArrayList<>();
        for (GrrrrreatParser.SoftIdentifierContext identifier : context.softIdentifier()) {
            tags.add(identifier.getText());
        }
        return tags;
    }

    static List<String> extractTagValues(GrrrrreatParser.TagValuesContext context) {
        if (context.tagList() != null) {
            return extractTagList(context.tagList());
        }
        List<String> tags = new ArrayList<>();
        for (GrrrrreatParser.SoftIdentifierContext identifier : context.softIdentifier()) {
            tags.add(identifier.getText());
        }
        return tags;
    }

    static void applyProperty(
            GrrrrreatParser.PropertyAssignmentContext assignment,
            BiConsumer<String, Object> consumer
    ) {
        if (assignment == null || assignment.key == null || assignment.value == null) {
            return;
        }
        consumer.accept(assignment.key.getText(), parseValue(assignment.value));
    }

    static Object parseValue(GrrrrreatParser.PropertyValueContext propertyValue) {
        if (propertyValue == null) {
            return null;
        }
        if (propertyValue.STRING() != null) {
            return unquote(propertyValue.STRING().getText());
        }
        if (propertyValue.NUMBER() != null) {
            String text = propertyValue.NUMBER().getText();
            return text.contains(".") ? Double.parseDouble(text) : Integer.parseInt(text);
        }
        if (propertyValue.TRUE() != null) {
            return Boolean.TRUE;
        }
        if (propertyValue.FALSE() != null) {
            return Boolean.FALSE;
        }
        if (propertyValue.NULL() != null) {
            return null;
        }
        return propertyValue.getText();
    }

    static void applyNodeStyleProperty(String key, Object value, Style.Builder styleBuilder) {
        switch (key) {
            case "shape" -> styleBuilder.shape(asString(value));
            case "fill" -> styleBuilder.fill(asString(value));
            case "stroke" -> styleBuilder.stroke(asString(value));
            case "color" -> styleBuilder.color(asString(value));
            case "strokeWidth" -> {
                if (value instanceof Number number) {
                    styleBuilder.strokeWidth(number.doubleValue());
                }
            }
            case "dashed" -> styleBuilder.dashed(Boolean.TRUE.equals(value));
            case "badge" -> styleBuilder.badge(asString(value));
            case "icon" -> styleBuilder.icon(asString(value));
            case "fontSize" -> {
                if (value instanceof Number number) {
                    styleBuilder.fontSize(number.intValue());
                }
            }
            default -> styleBuilder.extra(key, value);
        }
    }

    static void applyEdgeStyleProperty(String key, Object value, EdgeStyle.Builder edgeStyleBuilder) {
        switch (key) {
            case "stroke" -> edgeStyleBuilder.stroke(asString(value));
            case "color" -> edgeStyleBuilder.color(asString(value));
            case "strokeWidth" -> {
                if (value instanceof Number number) {
                    edgeStyleBuilder.strokeWidth(number.doubleValue());
                }
            }
            case "dashed" -> edgeStyleBuilder.dashed(Boolean.TRUE.equals(value));
            case "arrowHead" -> edgeStyleBuilder.arrowHead(asString(value));
            case "routing" -> edgeStyleBuilder.routing(asString(value));
            case "layout" -> edgeStyleBuilder.layout(asString(value));
            case "animated" -> edgeStyleBuilder.animated(Boolean.TRUE.equals(value));
            default -> edgeStyleBuilder.extra(key, value);
        }
    }

    static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    static String unquote(String text) {
        if (text == null || text.length() < 2) {
            return text == null ? "" : text;
        }
        String inner = text.substring(1, text.length() - 1);
        return inner.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\r", "\r");
    }

    static SourceSpan spanOf(String sourceName, ParserRuleContext context) {
        if (context == null || context.getStart() == null) {
            return SourceSpan.point(sourceName, 1, 1);
        }
        Token start = context.getStart();
        Token stop = context.getStop();
        if (stop == null || stop.getLine() < start.getLine()
                || (stop.getLine() == start.getLine() && stop.getCharPositionInLine() < start.getCharPositionInLine())) {
            return spanOfToken(sourceName, start);
        }
        SourceSpan startSpan = spanOfToken(sourceName, start);
        SourceSpan stopSpan = spanOfToken(sourceName, stop);
        return new SourceSpan(
                sourceName,
                startSpan.startLine(),
                startSpan.startColumn(),
                stopSpan.endLine(),
                stopSpan.endColumn()
        );
    }

    static SourceSpan spanOfToken(String sourceName, Token token) {
        int line = Math.max(1, token.getLine());
        int startColumn = Math.max(1, token.getCharPositionInLine() + 1);
        String text = token.getText() == null ? "" : token.getText();
        int length = Math.max(1, text.length());
        if (!text.contains("\n")) {
            return new SourceSpan(sourceName, line, startColumn, line, startColumn + length - 1);
        }
        String[] parts = text.split("\n", -1);
        int endLine = line + parts.length - 1;
        int endColumn = Math.max(1, parts[parts.length - 1].length());
        return new SourceSpan(sourceName, line, startColumn, endLine, endColumn);
    }
}
