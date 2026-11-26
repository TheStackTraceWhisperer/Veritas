package veritas.cli;

import veritas.cli.command.CommandRunner;

/**
 * Command-line entry point for validating and rendering {@code .vrt} models and views to HTML.
 */
public final class VeritasCliMain {

    private VeritasCliMain() {
    }

    public static void main(String[] arguments) {
        int exitCode = new CommandRunner(System.out, System.err).run(arguments);
        System.exit(exitCode);
    }
}
