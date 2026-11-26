package grrrrreat.dsl;

import groovy.lang.Closure;
import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.EdgeStyleRule;
import grrrrreat.view.StyleRule;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Compiles selector maps and Groovy predicate closures into {@link StyleRule} and {@link EdgeStyleRule} instances.
 */
final class StyleRuleSupport {

    private StyleRuleSupport() {
    }

    static StyleRule buildNodeRule(Map<String, Object> selector, Closure<?> body) {
        int specificity = 0;
        if (selector.containsKey("kind")) specificity += 10;
        if (selector.containsKey("tag") || selector.containsKey("tags")) specificity += 20;
        if (selector.containsKey("prop") || selector.containsKey("props")) specificity += 30;
        if (selector.containsKey("id")) specificity += 40;
        if (selector.containsKey("specificity")) {
            specificity = DslSupport.toInt(selector.get("specificity"), specificity);
        }

        Predicate<Element> matcher = el -> {
            if (selector.containsKey("kind")) {
                Object k = selector.get("kind");
                if (k instanceof Collection<?> col) {
                    if (!col.contains(el.kind())) return false;
                } else if (!Objects.equals(el.kind(), String.valueOf(k))) {
                    return false;
                }
            }
            if (selector.containsKey("tag") && !el.hasTag(String.valueOf(selector.get("tag")))) {
                return false;
            }
            if (selector.get("tags") instanceof Collection<?> col) {
                for (Object t : col) {
                    if (!el.hasTag(String.valueOf(t))) return false;
                }
            }
            if (selector.containsKey("id")) {
                Object idVal = selector.get("id");
                if (idVal instanceof Collection<?> col) {
                    if (!col.contains(el.id())) return false;
                } else if (!Objects.equals(el.id(), String.valueOf(idVal))) {
                    return false;
                }
            }
            Object propObj = selector.containsKey("prop") ? selector.get("prop") : selector.get("props");
            if (propObj instanceof Map<?, ?> propConds) {
                for (Map.Entry<?, ?> entry : propConds.entrySet()) {
                    if (!Objects.equals(el.prop(String.valueOf(entry.getKey())), entry.getValue())) {
                        return false;
                    }
                }
            }
            return true;
        };

        StyleBuilder sb = new StyleBuilder();
        DslSupport.runDelegate(body, sb);
        return new StyleRule(specificity, matcher, sb.build());
    }

    static StyleRule buildNodeRule(Closure<?> predicate, int specificity, Closure<?> body) {
        StyleBuilder sb = new StyleBuilder();
        DslSupport.runDelegate(body, sb);
        return new StyleRule(specificity, el -> DslSupport.toBoolean(predicate.call(el)), sb.build());
    }

    static EdgeStyleRule buildEdgeRule(Map<String, Object> selector, Closure<?> body) {
        int specificity = 0;
        if (selector.containsKey("kind")) specificity += 10;
        if (selector.containsKey("tag") || selector.containsKey("tags")) specificity += 20;
        if (selector.containsKey("prop") || selector.containsKey("props")) specificity += 30;
        if (selector.containsKey("source") || selector.containsKey("target")) specificity += 40;
        if (selector.containsKey("specificity")) {
            specificity = DslSupport.toInt(selector.get("specificity"), specificity);
        }

        Predicate<Relationship> matcher = rel -> {
            if (selector.containsKey("kind")) {
                Object k = selector.get("kind");
                if (k instanceof Collection<?> col) {
                    if (!col.contains(rel.kind())) return false;
                } else if (!Objects.equals(rel.kind(), String.valueOf(k))) {
                    return false;
                }
            }
            if (selector.containsKey("tag") && !rel.hasTag(String.valueOf(selector.get("tag")))) {
                return false;
            }
            if (selector.get("tags") instanceof Collection<?> col) {
                for (Object t : col) {
                    if (!rel.hasTag(String.valueOf(t))) return false;
                }
            }
            if (selector.containsKey("source")
                    && !Objects.equals(rel.source().id(), String.valueOf(selector.get("source")))) {
                return false;
            }
            if (selector.containsKey("target")
                    && !Objects.equals(rel.target().id(), String.valueOf(selector.get("target")))) {
                return false;
            }
            Object propObj = selector.containsKey("prop") ? selector.get("prop") : selector.get("props");
            if (propObj instanceof Map<?, ?> propConds) {
                for (Map.Entry<?, ?> entry : propConds.entrySet()) {
                    if (!Objects.equals(rel.prop(String.valueOf(entry.getKey())), entry.getValue())) {
                        return false;
                    }
                }
            }
            return true;
        };

        EdgeStyleBuilder eb = new EdgeStyleBuilder();
        DslSupport.runDelegate(body, eb);
        return new EdgeStyleRule(specificity, matcher, eb.build());
    }

    static EdgeStyleRule buildEdgeRule(Closure<?> predicate, int specificity, Closure<?> body) {
        EdgeStyleBuilder eb = new EdgeStyleBuilder();
        DslSupport.runDelegate(body, eb);
        return new EdgeStyleRule(specificity, r -> DslSupport.toBoolean(predicate.call(r)), eb.build());
    }
}
