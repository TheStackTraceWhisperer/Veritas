package grrrrreat.cli;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Parsed command-line arguments for {@link GrrrrreatCliMain}.
 */
public record CliArguments(
        String command,
        List<Path> inputFiles,
        Path viewsFile,
        Path outputFile,
        String viewKey,
        boolean helpRequested,
        String parseError
) {
    public static CliArguments parse(String[] rawArguments) {
        if (rawArguments == null || rawArguments.length == 0) {
            return helpArguments(null);
        }
        String first = rawArguments[0];
        if ("-h".equals(first) || "--help".equals(first) || "help".equals(first)) {
            return helpArguments(null);
        }
        return parseOptions(first, rawArguments);
    }

    private static CliArguments parseOptions(String command, String[] rawArguments) {
        List<Path> inputFiles = new ArrayList<>();
        Path viewsFile = null;
        Path outputFile = null;
        String viewKey = null;

        for (int index = 1; index < rawArguments.length; index++) {
            String token = rawArguments[index];
            switch (token) {
                case "-h", "--help" -> {
                    return helpArguments(null);
                }
                case "--views" -> {
                    if (index + 1 >= rawArguments.length) {
                        return errorArguments("Missing file path after --views");
                    }
                    viewsFile = Path.of(rawArguments[++index]);
                }
                case "--out", "-o" -> {
                    if (index + 1 >= rawArguments.length) {
                        return errorArguments("Missing file path after " + token);
                    }
                    outputFile = Path.of(rawArguments[++index]);
                }
                case "--view" -> {
                    if (index + 1 >= rawArguments.length) {
                        return errorArguments("Missing view key after --view");
                    }
                    viewKey = rawArguments[++index];
                }
                default -> {
                    if (token.startsWith("-")) {
                        return errorArguments("Unknown option: " + token);
                    }
                    inputFiles.add(Path.of(token));
                }
            }
        }
        return new CliArguments(command, List.copyOf(inputFiles), viewsFile, outputFile, viewKey, false, null);
    }

    private static CliArguments helpArguments(String parseError) {
        return new CliArguments("help", List.of(), null, null, null, true, parseError);
    }

    private static CliArguments errorArguments(String parseError) {
        return new CliArguments("help", List.of(), null, null, null, false, parseError);
    }
}
