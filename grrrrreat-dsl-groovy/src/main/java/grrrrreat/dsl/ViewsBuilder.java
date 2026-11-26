package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.GroovyObjectSupport;
import groovy.lang.MissingMethodException;
import grrrrreat.ext.ViewTransform;
import grrrrreat.model.Model;
import grrrrreat.view.ResolvedView;
import grrrrreat.view.Theme;
import grrrrreat.view.ViewProjector;
import grrrrreat.view.ViewSet;
import grrrrreat.view.ViewSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Groovy DSL builder for {@code views { ... }}.
 */
public final class ViewsBuilder extends GroovyObjectSupport {

    private static final Set<String> FRAGMENT_METHODS = Set.of(
            "view", "theme", "styles", "defaultTheme", "transform"
    );

    private final Model model;
    private final ViewDsl.ExecutionContext ctx;
    private final Map<String, Theme.Builder> themeBuilders = new LinkedHashMap<>();
    private final List<ViewSpec> viewSpecs = new ArrayList<>();
    private final List<ViewTransform> scriptTransforms = new ArrayList<>();
    private String defaultThemeName = "default";

    public ViewsBuilder(Model model, ViewDsl.ExecutionContext ctx) {
        this.model = model;
        this.ctx = ctx;
    }

    public Model getModel() {
        return model;
    }

    public void defaultTheme(String name) {
        if (name != null && !name.isBlank()) {
            this.defaultThemeName = name;
        }
    }

    public void theme(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ThemeBuilder.class) Closure<?> body
    ) {
        Theme.Builder tb = themeBuilders.computeIfAbsent(name, Theme::builder);
        ThemeBuilder dsl = new ThemeBuilder(tb);
        DslSupport.runDelegate(body, dsl);
    }

    public void styles(
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ThemeBuilder.class) Closure<?> body
    ) {
        theme("default", body);
    }

    public void view(
            String key,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ViewBuilder.class) Closure<?> body
    ) {
        ViewBuilder vb = new ViewBuilder(key, model, ctx);
        DslSupport.runDelegate(body, vb);
        viewSpecs.add(vb.build());
    }

    public void transform(Closure<?> fn) {
        if (fn != null) {
            scriptTransforms.add((v, m) -> (ResolvedView) fn.call(new Object[]{v, m}));
        }
    }

    public Object include(String path) {
        return ctx.evalFile(path);
    }

    boolean canHandleMethod(String name) {
        return FRAGMENT_METHODS.contains(name) || ctx.macros.containsKey(name);
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        if (ctx.macros.containsKey(name)) {
            return ctx.macros.get(name).apply(this, argArr);
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }

    public ViewSet build() {
        Map<String, Theme> themes = new LinkedHashMap<>();
        themeBuilders.forEach((k, v) -> themes.put(k, v.build()));

        List<ViewTransform> allGlobal = new ArrayList<>(ctx.globalTransforms);
        allGlobal.addAll(scriptTransforms);

        ViewProjector projector = new ViewProjector();
        Map<String, ResolvedView> resolvedViews = new LinkedHashMap<>();
        for (ViewSpec spec : viewSpecs) {
            ResolvedView rv = projector.project(model, spec, themes, defaultThemeName, allGlobal);
            resolvedViews.put(rv.key(), rv);
        }
        return new ViewSet(model, themes, resolvedViews);
    }
}
