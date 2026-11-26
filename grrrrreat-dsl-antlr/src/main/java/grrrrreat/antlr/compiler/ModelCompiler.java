package grrrrreat.antlr.compiler;

import grrrrreat.antlr.generated.GrrrrreatParser;
import grrrrreat.antlr.symbol.SymbolKind;
import grrrrreat.model.Element;
import grrrrreat.model.Model;
import grrrrreat.model.Relationship;
import grrrrreat.model.validation.SourceSpan;
import grrrrreat.model.validation.ValidationIssue;
import grrrrreat.model.vocabulary.ElementKind;
import grrrrreat.model.vocabulary.RelationKind;
import grrrrreat.model.vocabulary.Vocabulary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compiles {@code model}, element hierarchy, and relationship statements, then resolves forward
 * references and runs {@link Model#validate()}.
 */
final class ModelCompiler {

    private ModelCompiler() {
    }

    static void compileModelBlock(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ModelDeclarationContext modelContext
    ) {
        if (modelContext.STRING() != null) {
            context.modelName = SyntaxUtilities.unquote(modelContext.STRING().getText());
        }
        for (GrrrrreatParser.ModelStatementContext statement : modelContext.modelStatement()) {
            compileModelStatement(pipeline, context, sourceName, statement);
        }
    }

    private static void compileModelStatement(
            CompilationPipeline pipeline,
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ModelStatementContext statement
    ) {
        if (statement.importStatement() != null) {
            pipeline.handleImport(context, sourceName, statement.importStatement());
        } else if (statement.vocabularyDeclaration() != null) {
            VocabularyCompiler.compileVocabulary(pipeline, context, sourceName, statement.vocabularyDeclaration());
        } else if (statement.descriptionStatement() != null && statement.descriptionStatement().STRING() != null) {
            context.modelDescription = SyntaxUtilities.unquote(statement.descriptionStatement().STRING().getText());
        } else if (statement.propertyStatement() != null) {
            SyntaxUtilities.applyProperty(statement.propertyStatement().propertyAssignment(), context.modelProperties::put);
        } else if (statement.relationshipStatement() != null) {
            compileRelationship(context, sourceName, statement.relationshipStatement());
        } else if (statement.elementDeclaration() != null) {
            compileElement(context, sourceName, statement.elementDeclaration(), null);
        }
    }

    private static void compileElement(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ElementDeclarationContext elementContext,
            ElementSpecification parent
    ) {
        if (elementContext.kind == null || elementContext.identifier == null) {
            return;
        }
        String kind = elementContext.kind.getText();
        String id = elementContext.identifier.getText();
        SourceSpan kindSpan = SyntaxUtilities.spanOf(sourceName, elementContext.kind);
        SourceSpan idSpan = SyntaxUtilities.spanOf(sourceName, elementContext.identifier);

        validateElementKind(context, kind, id, kindSpan);
        if (context.elementSpecificationsById.containsKey(id)) {
            context.diagnostics.add(ValidationIssue.error(
                    "DUPLICATE_ELEMENT_ID", "Duplicate element id '" + id + "'", id, idSpan));
            return;
        }

        ElementSpecification specification = createElementSpecification(context, elementContext, parent, id, kind, idSpan);
        compileElementBody(context, sourceName, elementContext, specification);
        registerElementDeclaration(context, specification, idSpan);
    }

    private static void validateElementKind(
            CompilationContext context,
            String kind,
            String id,
            SourceSpan kindSpan
    ) {
        if (context.elementKinds.isEmpty()) {
            return;
        }
        if (context.elementKinds.containsKey(kind)) {
            context.symbols.addReference(SymbolKind.ELEMENT_KIND, kind, kindSpan);
            return;
        }
        context.reportUnknownElementKind(kind, id, kindSpan, " for element '" + id + "'");
        context.reportedUnknownElementIds.add(id);
    }

    private static ElementSpecification createElementSpecification(
            CompilationContext context,
            GrrrrreatParser.ElementDeclarationContext elementContext,
            ElementSpecification parent,
            String id,
            String kind,
            SourceSpan idSpan
    ) {
        String displayName = elementContext.displayName != null
                ? SyntaxUtilities.unquote(elementContext.displayName.getText()) : id;
        ElementSpecification specification = new ElementSpecification(id, kind, displayName, parent, idSpan);
        applyElementDefaults(context, specification, elementContext);
        context.elementSpecificationsById.put(id, specification);
        if (parent == null) {
            context.rootSpecifications.add(specification);
        } else {
            parent.children.add(specification);
        }
        return specification;
    }

    private static void applyElementDefaults(
            CompilationContext context,
            ElementSpecification specification,
            GrrrrreatParser.ElementDeclarationContext elementContext
    ) {
        ElementKind elementKind = context.elementKinds.get(specification.kind);
        if (elementKind != null) {
            specification.tags.addAll(elementKind.defaultTags());
            specification.properties.putAll(elementKind.defaultProperties());
        }
        if (elementContext.tagList() != null) {
            specification.tags.addAll(SyntaxUtilities.extractTagList(elementContext.tagList()));
        }
    }

    private static void compileElementBody(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ElementDeclarationContext elementContext,
            ElementSpecification specification
    ) {
        for (GrrrrreatParser.ElementStatementContext childStatement : elementContext.elementStatement()) {
            compileElementStatement(context, sourceName, childStatement, specification);
        }
    }

    private static void compileElementStatement(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.ElementStatementContext childStatement,
            ElementSpecification specification
    ) {
        if (childStatement.descriptionStatement() != null && childStatement.descriptionStatement().STRING() != null) {
            specification.description = SyntaxUtilities.unquote(childStatement.descriptionStatement().STRING().getText());
        } else if (childStatement.tagsStatement() != null && childStatement.tagsStatement().tagValues() != null) {
            specification.tags.addAll(SyntaxUtilities.extractTagValues(childStatement.tagsStatement().tagValues()));
        } else if (childStatement.propertyStatement() != null) {
            SyntaxUtilities.applyProperty(
                    childStatement.propertyStatement().propertyAssignment(), specification.properties::put);
        } else if (childStatement.relationshipStatement() != null) {
            compileRelationship(context, sourceName, childStatement.relationshipStatement());
        } else if (childStatement.elementDeclaration() != null) {
            compileElement(context, sourceName, childStatement.elementDeclaration(), specification);
        }
    }

    private static void registerElementDeclaration(
            CompilationContext context,
            ElementSpecification specification,
            SourceSpan idSpan
    ) {
        String detail = specification.kind + " " + specification.id + " \"" + specification.name + "\""
                + (specification.description.isBlank() ? "" : "\n\n" + specification.description);
        context.symbols.addDeclaration(SymbolKind.ELEMENT, specification.id, detail, idSpan);
    }

    private static void compileRelationship(
            CompilationContext context,
            String sourceName,
            GrrrrreatParser.RelationshipStatementContext relationshipContext
    ) {
        if (relationshipContext.source == null
                || relationshipContext.target == null
                || relationshipContext.operator == null) {
            return;
        }
        SourceSpan rawSourceSpan = SyntaxUtilities.spanOf(sourceName, relationshipContext.source);
        SourceSpan rawTargetSpan = SyntaxUtilities.spanOf(sourceName, relationshipContext.target);
        String rawSource = relationshipContext.source.getText();
        String rawTarget = relationshipContext.target.getText();
        context.symbols.addReference(SymbolKind.ELEMENT, rawSource, rawSourceSpan);
        context.symbols.addReference(SymbolKind.ELEMENT, rawTarget, rawTargetSpan);

        String operator = relationshipContext.operator.getText();
        boolean reverse = "<-".equals(operator);
        boolean undirectedOperator = "<->".equals(operator) || "--".equals(operator);

        String relationshipId = "rel-" + (context.pendingRelationships.size() + 1);
        String relationKindName = relationshipContext.relationKind != null
                ? relationshipContext.relationKind.getText() : "relatesTo";
        SourceSpan relationKindSpan = relationshipContext.relationKind != null
                ? SyntaxUtilities.spanOf(sourceName, relationshipContext.relationKind)
                : SyntaxUtilities.spanOf(sourceName, relationshipContext);
        validateRelationKind(context, relationshipContext, relationKindName, relationshipId, relationKindSpan);

        RelationKind relationKind = context.relationKinds.get(relationKindName);
        boolean directed = !undirectedOperator && (relationKind == null || relationKind.directed());
        String label = relationshipContext.label != null
                ? SyntaxUtilities.unquote(relationshipContext.label.getText()) : "";

        context.pendingRelationships.add(new PendingRelationship(
                relationshipId,
                reverse ? rawTarget : rawSource,
                reverse ? rawTargetSpan : rawSourceSpan,
                reverse ? rawSource : rawTarget,
                reverse ? rawSourceSpan : rawTargetSpan,
                relationKindName,
                relationKindSpan,
                label,
                directed,
                collectRelationshipTags(relationshipContext, relationKind),
                collectRelationshipProperties(relationshipContext, relationKind)
        ));
    }

    private static void validateRelationKind(
            CompilationContext context,
            GrrrrreatParser.RelationshipStatementContext relationshipContext,
            String relationKindName,
            String relationshipId,
            SourceSpan relationKindSpan
    ) {
        if (relationshipContext.relationKind == null) {
            return;
        }
        if (!context.relationKinds.isEmpty()
                && !"relatesTo".equals(relationKindName)
                && !context.relationKinds.containsKey(relationKindName)) {
            context.reportUnknownRelationKind(relationKindName, relationKindName, relationKindSpan, "");
            context.reportedUnknownRelationIds.add(relationshipId);
        } else if (context.relationKinds.containsKey(relationKindName)) {
            context.symbols.addReference(SymbolKind.RELATION_KIND, relationKindName, relationKindSpan);
        }
    }

    private static Set<String> collectRelationshipTags(
            GrrrrreatParser.RelationshipStatementContext relationshipContext,
            RelationKind relationKind
    ) {
        Set<String> tags = new LinkedHashSet<>();
        if (relationKind != null) {
            tags.addAll(relationKind.defaultTags());
        }
        if (relationshipContext.tagList() != null) {
            tags.addAll(SyntaxUtilities.extractTagList(relationshipContext.tagList()));
        }
        for (GrrrrreatParser.RelationshipBodyStatementContext body : relationshipContext.relationshipBodyStatement()) {
            if (body.tagsStatement() != null && body.tagsStatement().tagValues() != null) {
                tags.addAll(SyntaxUtilities.extractTagValues(body.tagsStatement().tagValues()));
            }
        }
        return tags;
    }

    private static Map<String, Object> collectRelationshipProperties(
            GrrrrreatParser.RelationshipStatementContext relationshipContext,
            RelationKind relationKind
    ) {
        Map<String, Object> properties = new LinkedHashMap<>();
        if (relationKind != null) {
            properties.putAll(relationKind.defaultProperties());
        }
        for (GrrrrreatParser.RelationshipBodyStatementContext body : relationshipContext.relationshipBodyStatement()) {
            if (body.propertyStatement() != null) {
                SyntaxUtilities.applyProperty(body.propertyStatement().propertyAssignment(), properties::put);
            }
        }
        return properties;
    }

    static Model resolveModel(CompilationContext context, Vocabulary vocabulary) {
        if (context.externalModel != null) {
            return context.externalModel;
        }
        if (context.modelName == null
                && context.elementSpecificationsById.isEmpty()
                && context.pendingRelationships.isEmpty()) {
            return null;
        }

        Map<String, Element> builtById = new LinkedHashMap<>();
        List<Element> roots = buildElementHierarchy(context, builtById);
        List<Relationship> relationships = resolvePendingRelationships(context, builtById);

        String effectiveName = (context.modelName == null || context.modelName.isBlank()) ? "Model" : context.modelName;
        Model model = new Model(
                effectiveName, context.modelDescription, vocabulary, roots,
                builtById, relationships, context.modelProperties);
        appendUncoveredValidationIssues(context, model);
        return model;
    }

    private static List<Element> buildElementHierarchy(
            CompilationContext context,
            Map<String, Element> builtById
    ) {
        List<Element> roots = new ArrayList<>(context.rootSpecifications.size());
        for (ElementSpecification rootSpecification : context.rootSpecifications) {
            roots.add(buildElement(rootSpecification, null, builtById));
        }
        return roots;
    }

    private static List<Relationship> resolvePendingRelationships(
            CompilationContext context,
            Map<String, Element> builtById
    ) {
        List<Relationship> relationships = new ArrayList<>();
        for (PendingRelationship pendingRelationship : context.pendingRelationships) {
            Relationship resolved = resolvePendingRelationship(context, builtById, pendingRelationship);
            if (resolved != null) {
                relationships.add(resolved);
            }
        }
        return relationships;
    }

    private static Relationship resolvePendingRelationship(
            CompilationContext context,
            Map<String, Element> builtById,
            PendingRelationship pendingRelationship
    ) {
        Element sourceElement = builtById.get(pendingRelationship.sourceId());
        Element targetElement = builtById.get(pendingRelationship.targetId());
        if (sourceElement == null) {
            context.reportUnknownElementReference(
                    pendingRelationship.sourceId(), pendingRelationship.sourceSpan(), builtById.keySet());
        }
        if (targetElement == null) {
            context.reportUnknownElementReference(
                    pendingRelationship.targetId(), pendingRelationship.targetSpan(), builtById.keySet());
        }
        if (sourceElement == null || targetElement == null) {
            return null;
        }
        return new Relationship(
                pendingRelationship.id(), sourceElement, targetElement,
                pendingRelationship.kind(), pendingRelationship.label(),
                pendingRelationship.directed(), pendingRelationship.tags(),
                pendingRelationship.properties(), pendingRelationship.kindSpan());
    }

    private static void appendUncoveredValidationIssues(CompilationContext context, Model model) {
        for (ValidationIssue issue : model.validate()) {
            boolean alreadyReportedElement = "UNKNOWN_ELEMENT_KIND".equals(issue.code())
                    && context.reportedUnknownElementIds.contains(issue.targetId());
            boolean alreadyReportedRelation = "UNKNOWN_RELATION_KIND".equals(issue.code())
                    && context.reportedUnknownRelationIds.contains(issue.targetId());
            if (!alreadyReportedElement && !alreadyReportedRelation) {
                context.diagnostics.add(issue);
            }
        }
    }

    private static Element buildElement(
            ElementSpecification specification,
            Element parent,
            Map<String, Element> builtById
    ) {
        Element element = new Element(
                specification.id, specification.kind, specification.name, specification.description,
                parent, specification.tags, specification.properties, specification.span);
        builtById.put(element.id(), element);
        for (ElementSpecification child : specification.children) {
            buildElement(child, element, builtById);
        }
        return element;
    }
}
