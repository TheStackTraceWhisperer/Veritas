package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.MissingMethodException;
import groovy.lang.Script;
import grrrrreat.model.Model;
import grrrrreat.view.ViewSet;

/**
 * Groovy {@link Script} base class for visualization/views DSL scripts.
 */
public abstract class ViewsScript extends Script {

    protected ViewDsl.ExecutionContext getCtx() {
        return (ViewDsl.ExecutionContext) getBinding().getVariable(ViewDsl.CONTEXT_BINDING_KEY);
    }

    public ViewSet views(
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ViewsBuilder.class) Closure<?> body
    ) {
        return views(getCtx().model, body);
    }

    public ViewSet views(
            Model m,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ViewsBuilder.class) Closure<?> body
    ) {
        ViewDsl.ExecutionContext ctx = getCtx();
        ViewsBuilder builder = new ViewsBuilder(m != null ? m : ctx.model, ctx);
        ctx.activeViewsBuilders.push(builder);
        try {
            DslSupport.runDelegate(body, builder);
            ViewSet built = builder.build();
            ctx.lastViewSet = built;
            return built;
        } finally {
            ctx.activeViewsBuilders.pop();
        }
    }

    public Object include(String path) {
        return getCtx().evalFile(path);
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        ViewDsl.ExecutionContext ctx = getCtx();
        if (!ctx.activeViewsBuilders.isEmpty()) {
            ViewsBuilder active = ctx.activeViewsBuilders.peek();
            if (active.canHandleMethod(name)) {
                return active.invokeMethod(name, argArr);
            }
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }
}
