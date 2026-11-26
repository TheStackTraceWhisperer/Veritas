package grrrrreat.lsp.feature;

import grrrrreat.antlr.DocumentAnalysis;
import grrrrreat.antlr.diagnostic.QuickFix;
import grrrrreat.lsp.protocol.LspConversions;
import org.eclipse.lsp4j.CodeAction;
import org.eclipse.lsp4j.CodeActionKind;
import org.eclipse.lsp4j.Command;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextEdit;
import org.eclipse.lsp4j.WorkspaceEdit;
import org.eclipse.lsp4j.jsonrpc.messages.Either;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts compiler {@link QuickFix} suggestions into LSP {@link CodeAction} workspace edits.
 */
public final class CodeActionProvider {

    private CodeActionProvider() {
    }

    public static List<Either<Command, CodeAction>> quickFixesForRange(
            DocumentAnalysis analysis,
            String uri,
            Range requestedRange
    ) {
        if (analysis == null) {
            return List.of();
        }
        List<Either<Command, CodeAction>> actions = new ArrayList<>();
        for (QuickFix quickFix : analysis.quickFixes()) {
            if (!uri.equals(quickFix.span().sourceName())) {
                continue;
            }
            Range fixRange = LspConversions.toRange(quickFix.span());
            if (LspConversions.rangesOverlap(fixRange, requestedRange)) {
                actions.add(Either.forRight(toQuickFixCodeAction(uri, quickFix, fixRange)));
            }
        }
        return actions;
    }

    private static CodeAction toQuickFixCodeAction(String uri, QuickFix quickFix, Range fixRange) {
        CodeAction action = new CodeAction(quickFix.title());
        action.setKind(CodeActionKind.QuickFix);
        action.setEdit(new WorkspaceEdit(Map.of(uri, List.of(new TextEdit(fixRange, quickFix.replacement())))));
        return action;
    }
}
