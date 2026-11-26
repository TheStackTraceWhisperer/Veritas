package grrrrreat.view.projection;

import grrrrreat.model.Element;
import grrrrreat.model.Relationship;
import grrrrreat.view.ViewSpecification;
import grrrrreat.view.style.EdgeStyle;
import grrrrreat.view.style.EdgeStyleRule;
import grrrrreat.view.style.Style;
import grrrrreat.view.style.StyleRule;
import grrrrreat.view.style.Theme;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Resolves themes and evaluates specificity-ordered node and edge style cascades.
 */
final class StyleResolver {

    private StyleResolver() {
    }

    static Theme resolveTheme(Map<String, Theme> themes, String themeName) {
        if (themes == null || themes.isEmpty()) {
            return null;
        }
        if (themeName != null && themes.containsKey(themeName)) {
            return themes.get(themeName);
        }
        return themes.get("default");
    }

    static List<StyleRule> orderedNodeRules(Theme theme, ViewSpecification specification) {
        List<StyleRule> rules = new ArrayList<>();
        if (theme != null) {
            theme.nodeRules().stream()
                    .sorted(Comparator.comparingInt(StyleRule::specificity))
                    .forEach(rules::add);
        }
        specification.nodeStyleRules().stream()
                .sorted(Comparator.comparingInt(StyleRule::specificity))
                .forEach(rules::add);
        return rules;
    }

    static List<EdgeStyleRule> orderedEdgeRules(Theme theme, ViewSpecification specification) {
        List<EdgeStyleRule> rules = new ArrayList<>();
        if (theme != null) {
            theme.edgeRules().stream()
                    .sorted(Comparator.comparingInt(EdgeStyleRule::specificity))
                    .forEach(rules::add);
        }
        specification.edgeStyleRules().stream()
                .sorted(Comparator.comparingInt(EdgeStyleRule::specificity))
                .forEach(rules::add);
        return rules;
    }

    static Style resolveNodeStyle(Element element, List<StyleRule> rules) {
        Style resolved = Style.EMPTY;
        for (StyleRule rule : rules) {
            if (rule.matcher().test(element)) {
                resolved = resolved.merge(rule.style());
            }
        }
        return resolved;
    }

    static EdgeStyle resolveEdgeStyle(Relationship relationship, List<EdgeStyleRule> rules) {
        EdgeStyle resolved = EdgeStyle.EMPTY;
        for (EdgeStyleRule rule : rules) {
            if (rule.matcher().test(relationship)) {
                resolved = resolved.merge(rule.style());
            }
        }
        return resolved;
    }
}
