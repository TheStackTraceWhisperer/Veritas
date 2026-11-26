package grrrrreat.antlr.compiler;

import grrrrreat.model.validation.SourceSpan;
import grrrrreat.view.ViewSpecification;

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
