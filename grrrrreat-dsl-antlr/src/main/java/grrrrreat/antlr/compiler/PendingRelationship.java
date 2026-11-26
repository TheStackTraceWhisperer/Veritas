package grrrrreat.antlr.compiler;

import grrrrreat.model.validation.SourceSpan;

import java.util.Map;
import java.util.Set;

/**
 * Parsed relationship awaiting forward-reference endpoint resolution.
 */
record PendingRelationship(
        String id,
        String sourceId,
        SourceSpan sourceSpan,
        String targetId,
        SourceSpan targetSpan,
        String kind,
        SourceSpan kindSpan,
        String label,
        boolean directed,
        Set<String> tags,
        Map<String, Object> properties
) {}
