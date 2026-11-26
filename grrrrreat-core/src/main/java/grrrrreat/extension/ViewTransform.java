package grrrrreat.extension;

import grrrrreat.model.Model;
import grrrrreat.view.ResolvedView;

/**
 * Post-projection intermediate-representation (IR) transform applied to a {@link ResolvedView}
 * before layout and rendering.
 */
@FunctionalInterface
public interface ViewTransform {

    ResolvedView transform(ResolvedView view, Model model);
}
