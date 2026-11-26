package veritas.antlr.compiler;

import veritas.model.validation.SourceSpan;
import veritas.view.ViewSpecification;

import java.util.List;

/**
 * Parsed view specification paired with element and theme references awaiting cross-reference validation.
 */
record PendingView(
        ViewSpecification.Builder specificationBuilder,
        List<ElementReference> elementReferences,
        String themeReference,
        SourceSpan themeReferenceSpan
) {
    record ElementReference(String id, SourceSpan span) {}
}
