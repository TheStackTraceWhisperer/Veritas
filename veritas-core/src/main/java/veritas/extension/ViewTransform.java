package veritas.extension;

import veritas.model.Model;
import veritas.view.ResolvedView;

/**
 * Post-projection intermediate-representation (IR) transform applied to a {@link ResolvedView}
 * before layout and rendering.
 */
@FunctionalInterface
public interface ViewTransform {

    ResolvedView transform(ResolvedView view, Model model);
}
