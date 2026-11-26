package grrrrreat.demo;

import grrrrreat.GrrrrreatEngine;
import grrrrreat.dsl.DriverDsl;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Pure Java runner executing Groovy driver scripts (or the built-in {@code examples/} driver scripts).
 */
public final class DemoRunner {

    private DemoRunner() {
    }

    public static void main(String[] args) {
        GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

        if (args.length > 0 && !args[0].startsWith("--")) {
            Path driverPath = Path.of(args[0]);
            Path outDir = null;
            for (int i = 1; i < args.length - 1; i++) {
                if ("--out".equals(args[i])) {
                    outDir = Path.of(args[i + 1]);
                    break;
                }
            }
            DriverDsl.DriverResult res = engine.runDriver(driverPath, outDir);
            System.out.println("Executed " + driverPath + " -> wrote " + res.writtenFiles().size() + " files");
            return;
        }

        Path outRoot = Path.of("demo-out");
        for (int i = 0; i < args.length - 1; i++) {
            if ("--out".equals(args[i])) {
                outRoot = Path.of(args[i + 1]);
            }
        }

        for (String example : List.of("commerce", "data-pipeline")) {
            Path driver = Path.of("examples", example, "render.groovy");
            if (Files.exists(driver)) {
                Path targetDir = outRoot.resolve(example);
                DriverDsl.DriverResult res = engine.runDriver(driver, targetDir);
                System.out.println("Executed " + driver + " -> wrote " + res.writtenFiles().size()
                        + " files into " + targetDir.toAbsolutePath().normalize());
            }
        }
    }
}
