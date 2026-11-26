package grrrrreat.antlr.diagnostic;

import java.util.Collection;
import java.util.Optional;

/**
 * Levenshtein distance helper for generating "Did you mean ...?" diagnostic hints and quick fixes.
 */
public final class DidYouMean {

    private DidYouMean() {
    }

    public static Optional<String> closest(String input, Collection<String> candidates) {
        if (input == null || input.isBlank() || candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        int maximumDistance = input.length() >= 6 ? 3 : 2;
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String candidate : candidates) {
            if (candidate == null || candidate.equals(input)) {
                continue;
            }
            int distance = levenshtein(input.toLowerCase(), candidate.toLowerCase());
            if (distance <= maximumDistance && distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return Optional.ofNullable(best);
    }

    private static int levenshtein(String first, String second) {
        int[] previousRow = new int[second.length() + 1];
        int[] currentRow = new int[second.length() + 1];
        for (int secondIndex = 0; secondIndex <= second.length(); secondIndex++) {
            previousRow[secondIndex] = secondIndex;
        }
        for (int firstIndex = 1; firstIndex <= first.length(); firstIndex++) {
            currentRow[0] = firstIndex;
            for (int secondIndex = 1; secondIndex <= second.length(); secondIndex++) {
                int cost = first.charAt(firstIndex - 1) == second.charAt(secondIndex - 1) ? 0 : 1;
                currentRow[secondIndex] = Math.min(
                        Math.min(currentRow[secondIndex - 1] + 1, previousRow[secondIndex] + 1),
                        previousRow[secondIndex - 1] + cost
                );
            }
            int[] temporary = previousRow;
            previousRow = currentRow;
            currentRow = temporary;
        }
        return previousRow[second.length()];
    }
}
