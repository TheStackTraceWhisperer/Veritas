package grrrrreat.dsl;

import groovy.lang.Closure;
import groovy.lang.DelegatesTo;
import groovy.lang.MissingMethodException;
import groovy.lang.Script;
import grrrrreat.model.Model;
import grrrrreat.model.Vocabulary;

/**
 * Groovy {@link Script} base class for model and vocabulary DSL scripts.
 */
public abstract class ModelScript extends Script {

    protected ModelDsl.ExecutionContext getCtx() {
        return (ModelDsl.ExecutionContext) getBinding().getVariable(ModelDsl.CONTEXT_BINDING_KEY);
    }

    public Model model(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = ModelBuilder.class) Closure<?> body
    ) {
        ModelDsl.ExecutionContext ctx = getCtx();
        ModelBuilder builder = new ModelBuilder(name, ctx);
        ctx.activeModelBuilders.push(builder);
        try {
            DslSupport.runDelegate(body, builder);
            Model built = builder.build();
            ctx.lastModel = built;
            return built;
        } finally {
            ctx.activeModelBuilders.pop();
        }
    }

    public Vocabulary vocabulary(
            String name,
            @DelegatesTo(strategy = Closure.DELEGATE_FIRST, value = VocabularyBuilder.class) Closure<?> body
    ) {
        ModelDsl.ExecutionContext ctx = getCtx();
        VocabularyBuilder builder = new VocabularyBuilder(name, ctx);
        DslSupport.runDelegate(body, builder);
        Vocabulary vocab = builder.build();
        ctx.vocabularies.put(vocab.name(), vocab);
        ctx.lastVocabulary = vocab;
        return vocab;
    }

    public Object include(String path) {
        return getCtx().evalFile(path);
    }

    public Object methodMissing(String name, Object args) {
        Object[] argArr = DslSupport.toArgArray(args);
        ModelDsl.ExecutionContext ctx = getCtx();
        if (!ctx.activeModelBuilders.isEmpty()) {
            ModelBuilder active = ctx.activeModelBuilders.peek();
            if (active.canHandleMethod(name)) {
                return active.invokeDslMethod(name, argArr);
            }
        }
        throw new MissingMethodException(name, this.getClass(), argArr);
    }
}
