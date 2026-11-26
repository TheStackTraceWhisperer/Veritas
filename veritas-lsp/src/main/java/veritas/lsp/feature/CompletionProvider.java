package veritas.lsp.feature;

import veritas.antlr.DocumentAnalysis;
import veritas.antlr.symbol.SymbolDeclaration;
import veritas.antlr.symbol.SymbolKind;
import org.eclipse.lsp4j.CompletionItem;
import org.eclipse.lsp4j.CompletionItemKind;
import org.eclipse.lsp4j.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Context-aware LSP completion provider for {@code .vrt} files.
 */
public final class CompletionProvider {

    private static final List<String> STRUCTURAL_KEYWORDS = List.of(
            "vocabulary", "model", "views", "view", "theme", "styles", "kind", "relation",
            "allows", "include", "exclude", "scope", "neighbors", "node", "edge", "edges",
            "import", "canvas", "tags", "description"
    );
    private static final List<String> SHAPES = List.of(
            "\"rounded\"", "\"box\"", "\"cylinder\"", "\"hexagon\"", "\"diamond\"", "\"pill\"", "\"person\""
    );
    private static final List<String> ICONS = List.of(
            "\"fa-solid fa-user\"", "\"fa-solid fa-server\"", "\"fa-solid fa-cubes\"", "\"fa-solid fa-cube\"",
            "\"fa-solid fa-database\"", "\"fa-solid fa-bolt\"", "\"fa-solid fa-cloud\"", "\"fa-solid fa-code\"",
            "\"fa-solid fa-plug\"", "\"fa-solid fa-table\"", "\"fa-solid fa-memory\"", "\"fa-solid fa-layer-group\"",
            "\"fa-solid fa-folder-open\"", "\"fa-solid fa-shield-halved\"", "\"fa-solid fa-globe\"",
            "\"fa-solid fa-gear\"", "\"fa-solid fa-diagram-project\""
    );
    private static final List<String> DIRECTIONS = List.of("TB", "LR", "BT", "RL");
    private static final List<String> ALGORITHMS = List.of(
            "\"layered\"", "\"stress\"", "\"mrtree\"", "\"radial\"", "\"force\"", "\"box\"", "\"rectpacking\""
    );
    private static final List<String> EDGE_ROUTINGS = List.of("\"orthogonal\"", "\"polyline\"", "\"splines\"");
    private static final List<String> EDGE_LAYOUTS = List.of("\"forward\"", "\"reverse\"");
    private static final List<String> ARROW_HEADS = List.of("\"solid\"", "\"hollow\"", "\"open\"", "\"none\"");
    private static final List<String> VIEWERS = List.of("elk", "force", "cytoscape", "force3d", "model");

    private CompletionProvider() {
    }

    public static List<CompletionItem> complete(String text, DocumentAnalysis analysis, Position position) {
        String linePrefix = linePrefixAt(text, position);
        String trimmed = linePrefix.trim();
        List<CompletionItem> items = new ArrayList<>();

        if (linePrefix.matches(".*(?:->|<-|<->|--)\\s*[^:]*:\\s*[A-Za-z0-9_-]*$")) {
            completeRelationKinds(analysis, items);
        } else if (isElementTargetContext(linePrefix, trimmed)) {
            completeElementIdentifiers(analysis, items);
        } else if (linePrefix.matches(".*\\bkind\\s*=\\s*[A-Za-z0-9_-]*$")) {
            completeElementKinds(analysis, items);
        } else if (isPropertyValueContext(linePrefix)) {
            completePropertyValues(linePrefix, items);
        } else {
            completeGeneral(analysis, items);
        }
        return items;
    }

    private static boolean isElementTargetContext(String linePrefix, String trimmed) {
        return linePrefix.matches(".*(?:->|<-|<->|--)\\s*[A-Za-z0-9_.-]*$")
                || trimmed.startsWith("scope ")
                || trimmed.startsWith("include ")
                || trimmed.startsWith("exclude ");
    }

    private static boolean isPropertyValueContext(String linePrefix) {
        return linePrefix.matches(".*\\bviewer\\s*=\\s*[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\bdirection\\s*=\\s*[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\balgorithm\\s*=\\s*\"?[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\bedgeRouting\\s*=\\s*\"?[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\bshape\\s*=\\s*\"?[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\bicon\\s*=\\s*\"?[A-Za-z0-9_ :-]*$")
                || linePrefix.matches(".*\\blayout\\s*=\\s*\"?[A-Za-z0-9_-]*$")
                || linePrefix.matches(".*\\barrowHead\\s*=\\s*\"?[A-Za-z0-9_-]*$");
    }

    private static void completeRelationKinds(DocumentAnalysis analysis, List<CompletionItem> items) {
        if (analysis != null) {
            for (String relationKind : analysis.symbols().declarationsOf(SymbolKind.RELATION_KIND).keySet()) {
                items.add(item(relationKind, CompletionItemKind.Method, "Relation kind"));
            }
        }
        items.add(item("relatesTo", CompletionItemKind.Method, "Default relation kind"));
    }

    private static void completeElementKinds(DocumentAnalysis analysis, List<CompletionItem> items) {
        if (analysis == null) {
            return;
        }
        for (String kind : analysis.symbols().declarationsOf(SymbolKind.ELEMENT_KIND).keySet()) {
            items.add(item(kind, CompletionItemKind.Class, "Element kind"));
        }
    }

    private static void completePropertyValues(String linePrefix, List<CompletionItem> items) {
        if (linePrefix.matches(".*\\bviewer\\s*=\\s*[A-Za-z0-9_-]*$")) {
            VIEWERS.forEach(viewer -> items.add(item(viewer, CompletionItemKind.EnumMember, "Built-in HTML viewer")));
        } else if (linePrefix.matches(".*\\bdirection\\s*=\\s*[A-Za-z0-9_-]*$")) {
            DIRECTIONS.forEach(direction ->
                    items.add(item(direction, CompletionItemKind.EnumMember, "Layout direction")));
        } else if (linePrefix.matches(".*\\balgorithm\\s*=\\s*\"?[A-Za-z0-9_-]*$")) {
            ALGORITHMS.forEach(algorithm ->
                    items.add(item(algorithm, CompletionItemKind.Value, "ELK layout algorithm")));
        } else if (linePrefix.matches(".*\\bedgeRouting\\s*=\\s*\"?[A-Za-z0-9_-]*$")) {
            EDGE_ROUTINGS.forEach(routing ->
                    items.add(item(routing, CompletionItemKind.Value, "ELK edge routing style")));
        } else if (linePrefix.matches(".*\\bshape\\s*=\\s*\"?[A-Za-z0-9_-]*$")) {
            SHAPES.forEach(shape -> items.add(item(shape, CompletionItemKind.Value, "Node shape")));
        } else if (linePrefix.matches(".*\\bicon\\s*=\\s*\"?[A-Za-z0-9_ :-]*$")) {
            ICONS.forEach(icon -> items.add(item(icon, CompletionItemKind.Value, "Webfont icon class (Font Awesome, etc.)")));
        } else if (linePrefix.matches(".*\\blayout\\s*=\\s*\"?[A-Za-z0-9_-]*$")) {
            EDGE_LAYOUTS.forEach(layout -> items.add(item(layout, CompletionItemKind.Value, "Edge layout rank direction")));
        } else if (linePrefix.matches(".*\\barrowHead\\s*=\\s*\"?[A-Za-z0-9_-]*$")) {
            ARROW_HEADS.forEach(arrowHead -> items.add(item(arrowHead, CompletionItemKind.Value, "Edge arrowhead style")));
        }
    }

    private static void completeGeneral(DocumentAnalysis analysis, List<CompletionItem> items) {
        if (analysis != null) {
            for (SymbolDeclaration declaration : analysis.symbols().declarationsOf(SymbolKind.ELEMENT_KIND).values()) {
                items.add(item(declaration.name(), CompletionItemKind.Class, declaration.detail()));
            }
            completeElementIdentifiers(analysis, items);
        }
        for (String keyword : STRUCTURAL_KEYWORDS) {
            items.add(item(keyword, CompletionItemKind.Keyword, "Veritas keyword"));
        }
    }

    private static void completeElementIdentifiers(DocumentAnalysis analysis, List<CompletionItem> items) {
        if (analysis == null) {
            return;
        }
        for (SymbolDeclaration declaration : analysis.symbols().declarationsOf(SymbolKind.ELEMENT).values()) {
            items.add(item(declaration.name(), CompletionItemKind.Variable, declaration.detail()));
        }
    }

    private static CompletionItem item(String label, CompletionItemKind kind, String detail) {
        CompletionItem completionItem = new CompletionItem(label);
        completionItem.setKind(kind);
        completionItem.setDetail(detail);
        return completionItem;
    }

    private static String linePrefixAt(String text, Position position) {
        String[] lines = text.split("\n", -1);
        int lineIndex = position.getLine();
        if (lineIndex < 0 || lineIndex >= lines.length) {
            return "";
        }
        String line = lines[lineIndex];
        int end = Math.min(Math.max(0, position.getCharacter()), line.length());
        return line.substring(0, end);
    }
}
