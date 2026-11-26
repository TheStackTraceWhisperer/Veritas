package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import grrrrreat.view.CanvasStyle;
import grrrrreat.view.Theme;

import java.util.Map;

/**
 * Groovy DSL builder for configuring canvas, node, and edge styling rules inside a {@link Theme}.
 */
public final class ThemeBuilder {

    private final Theme.Builder themeBuilder;

    public ThemeBuilder(Theme.Builder themeBuilder) {
        this.themeBuilder = themeBuilder;
    }

    @SuppressWarnings("unchecked")
    public void canvas(Map<String, Object> args) {
        if (args == null) {
            return;
        }
        CanvasStyle.Builder cb = CanvasStyle.builder();
        if (args.get("background") != null) {
            cb.background(args.get("background").toString());
        }
        if (args.get("font") != null) {
            cb.font(args.get("font").toString());
        }
        if (args.get("extra") instanceof Map<?, ?> extra) {
            cb.extra((Map<String, Object>) extra);
        }
        themeBuilder.canvas(cb.build());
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
        themeBuilder.nodeRule(StyleRuleSupport.buildNodeRule(selector != null ? selector : Map.of(), body));
    }

    public void style(
            Closure<?> predicate,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = StyleBuilder.class) Closure<?> body
    ) {
        themeBuilder.nodeRule(StyleRuleSupport.buildNodeRule(predicate, 30, body));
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
        themeBuilder.edgeRule(StyleRuleSupport.buildEdgeRule(selector != null ? selector : Map.of(), body));
    }

    public void edgeStyle(
            Closure<?> predicate,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = EdgeStyleBuilder.class) Closure<?> body
    ) {
        themeBuilder.edgeRule(StyleRuleSupport.buildEdgeRule(predicate, 30, body));
    }
}
