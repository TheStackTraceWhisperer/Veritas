package grrrrreat.view;

import grrrrreat.view.style.CanvasStyle;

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
public final class ResolvedView {

    public static final String DEFAULT_VIEWER = "elk";

    private final String key;
    private final String title;
    private final String description;
    private final String viewer;
    private final boolean animateEdges;
    private final LayoutConfiguration layout;
    private final CanvasStyle canvas;
    private final List<ResolvedNode> nodes;
    private final List<ResolvedEdge> edges;
    private final Map<String, Object> extensions;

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

    public ResolvedView(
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
        this.key = Objects.requireNonNull(key, "key must not be null");
        this.title = title == null || title.isBlank() ? key : title;
        this.description = description == null ? "" : description;
        this.viewer = (viewer == null || viewer.isBlank()) ? DEFAULT_VIEWER : viewer.trim();
        this.animateEdges = animateEdges;
        this.layout = layout == null ? LayoutConfiguration.DEFAULT : layout;
        this.canvas = canvas == null ? CanvasStyle.DEFAULT : canvas;
        this.nodes = List.copyOf(nodes == null ? List.of() : nodes);
        this.edges = List.copyOf(edges == null ? List.of() : edges);
        this.extensions = Collections.unmodifiableMap(new LinkedHashMap<>(extensions == null ? Map.of() : extensions));
    }

    public String key() {
        return key;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public String viewer() {
        return viewer;
    }

    public boolean animateEdges() {
        return animateEdges;
    }

    public LayoutConfiguration layout() {
        return layout;
    }

    public CanvasStyle canvas() {
        return canvas;
    }

    public List<ResolvedNode> nodes() {
        return nodes;
    }

    public List<ResolvedEdge> edges() {
        return edges;
    }

    public Map<String, Object> extensions() {
        return extensions;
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
        return new ResolvedView(key, title, description, viewer, animateEdges, layout, canvas, newNodes, newEdges, extensions);
    }

    public ResolvedView withExtensions(Map<String, Object> newExtensions) {
        return new ResolvedView(key, title, description, viewer, animateEdges, layout, canvas, nodes, edges, newExtensions);
    }
}
