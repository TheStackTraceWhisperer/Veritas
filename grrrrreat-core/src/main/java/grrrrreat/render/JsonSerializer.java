package grrrrreat.render;

import grrrrreat.model.Relationship;
import grrrrreat.view.LayoutConfiguration;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ResolvedNode;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.style.CanvasStyle;
import grrrrreat.view.style.EdgeStyle;
import grrrrreat.view.style.Style;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure Java JSON serializer for embedding {@link ResolvedView} intermediate representation payloads
 * safely inside HTML {@code <script>} blocks.
 */
final class JsonSerializer {

    private JsonSerializer() {
    }

    static String serializeViewMap(List<ResolvedView> views) {
        StringBuilder builder = new StringBuilder("{");
        for (int index = 0; index < views.size(); index++) {
            if (index > 0) {
                builder.append(",");
            }
            ResolvedView view = views.get(index);
            builder.append(quote(view.key())).append(":");
            appendView(builder, view);
        }
        return builder.append("}").toString();
    }

    private static void appendView(StringBuilder builder, ResolvedView view) {
        builder.append("{");
        field(builder, "key", view.key(), true);
        field(builder, "title", view.title(), true);
        field(builder, "description", view.description(), true);
        field(builder, "viewer", view.viewer(), true);
        field(builder, "animateEdges", view.animateEdges(), true);
        builder.append("\"layout\":");
        appendLayout(builder, view.layout());
        builder.append(",\"canvas\":");
        appendCanvas(builder, view.canvas());
        builder.append(",\"nodes\":");
        appendNodes(builder, view.nodes());
        builder.append(",\"edges\":");
        appendEdges(builder, view.edges());
        builder.append(",\"extensions\":");
        appendValue(builder, view.extensions());
        builder.append("}");
    }

    private static void appendLayout(StringBuilder builder, LayoutConfiguration layout) {
        builder.append("{");
        field(builder, "direction", layout.direction().name(), true);
        field(builder, "rankSpacing", layout.rankSpacing(), true);
        field(builder, "nodeSpacing", layout.nodeSpacing(), true);
        field(builder, "clusterPadding", layout.clusterPadding(), true);
        field(builder, "hints", layout.hints(), false);
        builder.append("}");
    }

    private static void appendCanvas(StringBuilder builder, CanvasStyle canvas) {
        builder.append("{");
        field(builder, "background", canvas.background(), true);
        field(builder, "font", canvas.font(), true);
        field(builder, "extra", canvas.extras(), false);
        builder.append("}");
    }

    private static void appendNodes(StringBuilder builder, List<ResolvedNode> nodes) {
        builder.append("[");
        for (int index = 0; index < nodes.size(); index++) {
            if (index > 0) {
                builder.append(",");
            }
            appendNode(builder, nodes.get(index));
        }
        builder.append("]");
    }

    private static void appendNode(StringBuilder builder, ResolvedNode node) {
        builder.append("{");
        field(builder, "id", node.id(), true);
        field(builder, "qualifiedId", node.element().qualifiedId(), true);
        field(builder, "depth", node.element().depth(), true);
        field(builder, "kind", node.element().kind(), true);
        field(builder, "name", node.element().name(), true);
        field(builder, "description", node.element().description(), true);
        field(builder, "parentNodeId", node.parentNodeId(), true);
        field(builder, "cluster", node.cluster(), true);
        field(builder, "label", node.label(), true);
        field(builder, "sublabel", node.sublabel(), true);
        field(builder, "tags", node.element().tags(), true);
        field(builder, "props", node.element().properties(), true);
        builder.append("\"style\":");
        appendNodeStyle(builder, node.style());
        builder.append(",\"metadata\":");
        appendValue(builder, node.metadata());
        builder.append("}");
    }

    private static void appendNodeStyle(StringBuilder builder, Style style) {
        builder.append("{");
        field(builder, "shape", style.shape(), true);
        field(builder, "fill", style.fill(), true);
        field(builder, "stroke", style.stroke(), true);
        field(builder, "color", style.color(), true);
        field(builder, "strokeWidth", style.strokeWidth(), true);
        field(builder, "dashed", style.dashed(), true);
        field(builder, "badge", style.badge(), true);
        field(builder, "icon", style.icon(), true);
        field(builder, "fontSize", style.fontSize(), true);
        field(builder, "extra", style.extras(), false);
        builder.append("}");
    }

    private static void appendEdges(StringBuilder builder, List<ResolvedEdge> edges) {
        builder.append("[");
        for (int index = 0; index < edges.size(); index++) {
            if (index > 0) {
                builder.append(",");
            }
            appendEdge(builder, edges.get(index));
        }
        builder.append("]");
    }

    private static void appendEdge(StringBuilder builder, ResolvedEdge edge) {
        builder.append("{");
        field(builder, "id", edge.id(), true);
        field(builder, "sourceId", edge.sourceId(), true);
        field(builder, "targetId", edge.targetId(), true);
        field(builder, "kind", edge.kind(), true);
        field(builder, "label", edge.label(), true);
        field(builder, "directed", edge.directed(), true);
        field(builder, "implied", edge.implied(), true);
        field(builder, "tags", collectMergedEdgeTags(edge), true);
        field(builder, "props", collectMergedEdgeProperties(edge), true);
        builder.append("\"style\":");
        appendEdgeStyle(builder, edge.style());
        builder.append(",\"metadata\":");
        appendValue(builder, edge.metadata());
        builder.append("}");
    }

    private static Set<String> collectMergedEdgeTags(ResolvedEdge edge) {
        Set<String> mergedTags = new LinkedHashSet<>();
        for (Relationship relationship : edge.sourceRelationships()) {
            mergedTags.addAll(relationship.tags());
        }
        return mergedTags;
    }

    private static Map<String, Object> collectMergedEdgeProperties(ResolvedEdge edge) {
        Map<String, Object> mergedProperties = new LinkedHashMap<>();
        for (Relationship relationship : edge.sourceRelationships()) {
            mergedProperties.putAll(relationship.properties());
        }
        return mergedProperties;
    }

    private static void appendEdgeStyle(StringBuilder builder, EdgeStyle style) {
        builder.append("{");
        field(builder, "stroke", style.stroke(), true);
        field(builder, "color", style.color(), true);
        field(builder, "strokeWidth", style.strokeWidth(), true);
        field(builder, "dashed", style.dashed(), true);
        field(builder, "arrowHead", style.arrowHead(), true);
        field(builder, "routing", style.routing(), true);
        field(builder, "layout", style.layout(), true);
        field(builder, "animated", style.animated(), true);
        field(builder, "extra", style.extras(), false);
        builder.append("}");
    }

    private static void field(StringBuilder builder, String name, Object value, boolean comma) {
        builder.append(quote(name)).append(":");
        appendValue(builder, value);
        if (comma) {
            builder.append(",");
        }
    }

    private static void appendValue(StringBuilder builder, Object value) {
        if (value == null) {
            builder.append("null");
        } else if (value instanceof Boolean || value instanceof Number) {
            builder.append(value);
        } else if (value instanceof CharSequence || value instanceof Enum<?>) {
            builder.append(quote(value.toString()));
        } else if (value instanceof Map<?, ?> map) {
            appendMap(builder, map);
        } else if (value instanceof Collection<?> collection) {
            appendCollection(builder, collection);
        } else {
            builder.append(quote(String.valueOf(value)));
        }
    }

    private static void appendMap(StringBuilder builder, Map<?, ?> map) {
        builder.append("{");
        Iterator<? extends Map.Entry<?, ?>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<?, ?> entry = iterator.next();
            builder.append(quote(String.valueOf(entry.getKey()))).append(":");
            appendValue(builder, entry.getValue());
            if (iterator.hasNext()) {
                builder.append(",");
            }
        }
        builder.append("}");
    }

    private static void appendCollection(StringBuilder builder, Collection<?> collection) {
        builder.append("[");
        Iterator<?> iterator = collection.iterator();
        while (iterator.hasNext()) {
            appendValue(builder, iterator.next());
            if (iterator.hasNext()) {
                builder.append(",");
            }
        }
        builder.append("]");
    }

    static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder escaped = new StringBuilder("\"");
        for (int index = 0; index < text.length(); index++) {
            appendEscapedCharacter(escaped, text.charAt(index));
        }
        return escaped.append('"').toString();
    }

    private static void appendEscapedCharacter(StringBuilder escaped, char character) {
        switch (character) {
            case '"' -> escaped.append("\\\"");
            case '\\' -> escaped.append("\\\\");
            case '\b' -> escaped.append("\\b");
            case '\f' -> escaped.append("\\f");
            case '\n' -> escaped.append("\\n");
            case '\r' -> escaped.append("\\r");
            case '\t' -> escaped.append("\\t");
            case '<' -> escaped.append("\\u003c");
            case '>' -> escaped.append("\\u003e");
            case '&' -> escaped.append("\\u0026");
            default -> escaped.append(
                    character < 0x20 ? String.format("\\u%04x", (int) character) : character);
        }
    }
}
