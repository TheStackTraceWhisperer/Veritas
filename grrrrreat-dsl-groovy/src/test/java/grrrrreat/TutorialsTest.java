package grrrrreat;

import grrrrreat.dsl.DriverDsl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies every progressive tutorial lesson under {@code tutorials/} loads, validates, and renders cleanly.
 */
class TutorialsTest {

    private final GrrrrreatEngine engine = GrrrrreatEngine.createDefault();

    @Test
    void allTutorialLessonsExecuteCleanly(@TempDir Path tmp) throws IOException {
        Path tutorialsRoot = TestPaths.repoPath("tutorials");
        List<Path> lessonDrivers;
        try (Stream<Path> dirs = Files.list(tutorialsRoot)) {
            lessonDrivers = dirs
                    .filter(Files::isDirectory)
                    .sorted()
                    .map(dir -> dir.resolve("render.groovy"))
                    .filter(Files::exists)
                    .toList();
        }

        assertEquals(7, lessonDrivers.size(), "Expected all 7 tutorial lessons under tutorials/");

        for (Path driver : lessonDrivers) {
            String lessonName = driver.getParent().getFileName().toString();
            Path outDir = tmp.resolve(lessonName);
            DriverDsl.DriverResult result = engine.runDriver(driver, outDir);

            assertFalse(result.writtenFiles().isEmpty(), "Lesson " + lessonName + " wrote no files");
            Path indexHtml = outDir.resolve("index.html");
            assertTrue(Files.exists(indexHtml), "Lesson " + lessonName + " missing index.html");
            String html = Files.readString(indexHtml);
            assertTrue(html.contains("<!DOCTYPE html>"));
            assertTrue(html.contains("VIEW_DATA"));
        }
    }
}
