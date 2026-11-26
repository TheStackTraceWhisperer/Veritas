package grrrrreat.view;

import grrrrreat.view.style.CanvasStyle;
import lombok.With;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/**
 * Viewer-agnostic intermediate representation (IR) of a projected diagram view.
 */
@lombok.Builder(toBuilder = true, builderClassName = "Builder")
@With
public record ResolvedView(
        String key,
        String title,
        String description,
        String viewer,
        boolean animateEdges,
        LayoutConfiguration layout,
        CanvasStyle canvas,
        List<ResolvedNode> nodes,
        List<ResolvedEdge> edges,
        Map<String, Object> extensions
) {
    public static final String DEFAULT_VIEWER = "elk";

    public ResolvedView(
            String key,
            String title,
            String description,
            LayoutConfiguration layout,
            CanvasStyle canvas,
            List<ResolvedNode> nodes,
            List<ResolvedEdge> edges,
            Map<String, Object> extensions
    ) {
        this(key, title, description, DEFAULT_VIEWER, false, layout, canvas, nodes, edges, extensions);
    }

    public ResolvedView(
            String key,
            String title,
            String description,
            String viewer,
            LayoutConfiguration layout,
            CanvasStyle canvas,
            List<ResolvedNode> nodes,
            List<ResolvedEdge> edges,
            Map<String, Object> extensions
    ) {
        this(key, title, description, viewer, false, layout, canvas, nodes, edges, extensions);
    }

    public ResolvedView {
        Objects.requireNonNull(key, "key must not be null");
        title = title == null || title.isBlank() ? key : title;
        description = description == null ? "" : description;
        viewer = (viewer == null || viewer.isBlank()) ? DEFAULT_VIEWER : viewer.trim();
        layout = layout == null ? LayoutConfiguration.DEFAULT : layout;
        canvas = canvas == null ? CanvasStyle.DEFAULT : canvas;
        nodes = List.copyOf(nodes == null ? List.of() : nodes);
        edges = List.copyOf(edges == null ? List.of() : edges);
        extensions = Collections.unmodifiableMap(new LinkedHashMap<>(extensions == null ? Map.of() : extensions));
    }

    public Optional<ResolvedNode> findNode(String id) {
        return nodes.stream().filter(node -> node.id().equals(id)).findFirst();
    }

    public ResolvedNode node(String id) {
        return findNode(id).orElseThrow(() -> new NoSuchElementException("No node '" + id + "' in view '" + key + "'"));
    }

    public List<ResolvedNode> topLevelNodes() {
        return nodes.stream().filter(node -> node.parentNodeId() == null).toList();
    }

    public List<ResolvedNode> childrenOf(String nodeId) {
        return nodes.stream().filter(node -> Objects.equals(node.parentNodeId(), nodeId)).toList();
    }

    public ResolvedView withNodesAndEdges(List<ResolvedNode> newNodes, List<ResolvedEdge> newEdges) {
        return withNodes(newNodes).withEdges(newEdges);
    }
}
