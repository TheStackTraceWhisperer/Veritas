package grrrrreat.cli;

import grrrrreat.cli.command.CommandRunner;

/**
 * Command-line entry point for validating and rendering {@code .grr} models and views to HTML.
 */
public final class GrrrrreatCliMain {

    private GrrrrreatCliMain() {
    }

    public static void main(String[] arguments) {
        int exitCode = new CommandRunner(System.out, System.err).run(arguments);
        System.exit(exitCode);
    }
}
