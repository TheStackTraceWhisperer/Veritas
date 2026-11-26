package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.MissingMethodException;
import grrrrreat.ext.ImpliedRelationshipStrategy;
import grrrrreat.model.Model;
import grrrrreat.model.Relationship;
import grrrrreat.view.LayoutConfig;
import grrrrreat.view.ResolvedEdge;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.SelectionStep;
import grrrrreat.view.ViewSpec;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Groovy DSL builder for {@code view("key") { ... }}.
 */
public final class ViewBuilder extends GroovyObjectSupport {

    private final ViewSpec.Builder specBuilder;
    private final Model model;
    private final ViewDsl.ExecutionContext ctx;

    public ViewBuilder(String key, Model model, ViewDsl.ExecutionContext ctx) {
        this.specBuilder = ViewSpec.builder(key);
        this.model = model;
        this.ctx = ctx;
    }

    public Model getModel() {
        return model;
    }

    public void title(String title) {
        specBuilder.title(title);
    }

    public void description(String description) {
        specBuilder.description(description);
    }

    public void useTheme(String themeName) {
        specBuilder.themeName(themeName);
    }

    public void theme(String themeName) {
        useTheme(themeName);
    }

    public void viewer(String viewerName) {
        specBuilder.viewer(viewerName);
    }

    @SuppressWarnings("unchecked")
    public void layout(Map<String, Object> args) {
        if (args == null) {
            return;
        }
        LayoutConfig.Builder lb = LayoutConfig.builder();
        if (args.get("direction") != null) {
            lb.direction(LayoutConfig.Direction.parse(args.get("direction").toString()));
        }
        if (args.get("rankSpacing") != null) {
            lb.rankSpacing(DslSupport.toInt(args.get("rankSpacing"), 72));
        }
        if (args.get("nodeSpacing") != null) {
            lb.nodeSpacing(DslSupport.toInt(args.get("nodeSpacing"), 44));
        }
        if (args.get("clusterPadding") != null) {
            lb.clusterPadding(DslSupport.toInt(args.get("clusterPadding"), 24));
        }
        if (args.get("hints") instanceof Map<?, ?> hints) {
            lb.hints((Map<String, Object>) hints);
        }
        specBuilder.layout(lb.build());
    }

    public void includeAll() {
        specBuilder.addSelectionStep(new SelectionStep.IncludeAll());
    }

    public void include(String... ids) {
        Set<String> idSet = Set.of(ids);
        specBuilder.addSelectionStep(new SelectionStep.IncludePredicate(el -> idSet.contains(el.id())));
    }

    public void include(Closure<?> predicate) {
        specBuilder.addSelectionStep(new SelectionStep.IncludePredicate(el -> DslSupport.toBoolean(predicate.call(el))));
    }

    public void includeKind(String... kinds) {
        Set<String> set = Set.of(kinds);
        specBuilder.addSelectionStep(new SelectionStep.IncludePredicate(el -> set.contains(el.kind())));
    }

    public void includeTag(String... tags) {
        Set<String> set = Set.of(tags);
        specBuilder.addSelectionStep(new SelectionStep.IncludePredicate(el -> set.stream().anyMatch(el::hasTag)));
    }

    public void exclude(String... ids) {
        Set<String> idSet = Set.of(ids);
        specBuilder.addSelectionStep(new SelectionStep.ExcludePredicate(el -> idSet.contains(el.id())));
    }

    public void exclude(Closure<?> predicate) {
        specBuilder.addSelectionStep(new SelectionStep.ExcludePredicate(el -> DslSupport.toBoolean(predicate.call(el))));
    }

    public void excludeKind(String... kinds) {
        Set<String> set = Set.of(kinds);
        specBuilder.addSelectionStep(new SelectionStep.ExcludePredicate(el -> set.contains(el.kind())));
    }

    public void excludeTag(String... tags) {
        Set<String> set = Set.of(tags);
        specBuilder.addSelectionStep(new SelectionStep.ExcludePredicate(el -> set.stream().anyMatch(el::hasTag)));
    }

    public void scope(String id) {
        scope(id, 1);
    }

    public void scope(String id, int depth) {
        specBuilder.addSelectionStep(new SelectionStep.Scope(id, depth));
    }

    public void scope(Map<String, Object> opts, String id) {
        int depth = opts != null && opts.containsKey("depth") ? DslSupport.toInt(opts.get("depth"), 1) : 1;
        specBuilder.addSelectionStep(new SelectionStep.Scope(id, depth));
    }

    public void includeNeighbors() {
        includeNeighbors(1);
    }

    public void includeNeighbors(int depth) {
        specBuilder.addSelectionStep(new SelectionStep.IncludeNeighbors(depth));
    }

    public void includeNeighbors(Map<String, Object> opts) {
        int depth = opts != null && opts.containsKey("depth") ? DslSupport.toInt(opts.get("depth"), 1) : 1;
        specBuilder.addSelectionStep(new SelectionStep.IncludeNeighbors(depth));
    }

    public void includeAncestors(boolean include) {
        specBuilder.includeAncestors(include);
    }

    public void collapseClusters(boolean collapse) {
        specBuilder.collapseClusters(collapse);
    }

    public void impliedRelationships(boolean implied) {
        specBuilder.impliedRelationships(implied);
    }

    public void animateEdges(boolean animate) {
        specBuilder.animateEdges(animate);
    }

    public void filterEdges(Closure<?> predicate) {
        specBuilder.edgeFilter(r -> DslSupport.toBoolean(predicate.call(r)));
    }

    public void nodeLabel(Closure<?> formatter) {
        specBuilder.nodeLabelFormatter(el -> {
            Object res = formatter.call(el);
            return res == null ? null : res.toString();
        });
    }

    public void edgeLabel(Closure<?> formatter) {
        specBuilder.edgeLabelFormatter(rel -> {
            Object res = formatter.call(rel);
            return res == null ? null : res.toString();
        });
    }

    public void style(
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = StyleBuilder.class) Closure<?> body
    ) {
        style(Map.of(), body);
    }

    public void style(
            Map<String, Object> selector,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = StyleBuilder.class) Closure<?> body
    ) {
        specBuilder.addNodeStyleRule(StyleRuleSupport.buildNodeRule(selector != null ? selector : Map.of(), body));
    }

    public void style(
            Closure<?> predicate,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = StyleBuilder.class) Closure<?> body
    ) {
        specBuilder.addNodeStyleRule(StyleRuleSupport.buildNodeRule(predicate, 30, body));
    }

    public void edgeStyle(
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = EdgeStyleBuilder.class) Closure<?> body
    ) {
        edgeStyle(Map.of(), body);
    }

    public void edgeStyle(
            Map<String, Object> selector,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = EdgeStyleBuilder.class) Closure<?> body
    ) {
        specBuilder.addEdgeStyleRule(StyleRuleSupport.buildEdgeRule(selector != null ? selector : Map.of(), body));
    }

    public void edgeStyle(
            Closure<?> predicate,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = EdgeStyleBuilder.class) Closure<?> body
    ) {
        specBuilder.addEdgeStyleRule(StyleRuleSupport.buildEdgeRule(predicate, 30, body));
    }

    public void impliedStrategy(ImpliedRelationshipStrategy strategy) {
        specBuilder.impliedStrategy(strategy);
    }

    @SuppressWarnings("unchecked")
    public void impliedStrategy(Closure<?> fn) {
        specBuilder.impliedStrategy((src, tgt, rels, fmt) ->
                (List<ResolvedEdge>) fn.call(new Object[]{src, tgt, rels, fmt}));
    }

    public void transform(Closure<?> fn) {
        if (fn != null) {
            specBuilder.addViewTransform((v, m) -> (ResolvedView) fn.call(new Object[]{v, m}));
        }
    }

    public void ext(String key, Object value) {
        specBuilder.extension(key, value);
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        if (ctx.macros.containsKey(name)) {
            return ctx.macros.get(name).apply(this, argArr);
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }

    public ViewSpec build() {
        return specBuilder.build();
    }
}
