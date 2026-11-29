package utils;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Writes environment.properties into the Allure results directory so the report's
 * "Environment" widget shows what the run really used (target URL, Java, OS, selected groups)
 * instead of hard-coded text. Never fails the run.
 */
public final class AllureEnvironment {

    private AllureEnvironment() {
    }

    public static void write() {
        try {
            Path resultsDir = Path.of(
                    System.getProperty("allure.results.directory", "target/allure-results").trim()
            );
            Files.createDirectories(resultsDir);

            Properties environment = new Properties();
            environment.setProperty("Target API", "Practice Software Testing");
            environment.setProperty(
                    "Base URL",
                    ConfigReader.getBaseUrl().replaceFirst("^https?://", "")
            );
            environment.setProperty("Test groups", System.getProperty("groups", "all"));
            environment.setProperty("Java", System.getProperty("java.version"));
            environment.setProperty("OS", System.getProperty("os.name"));
            environment.setProperty("Stack", "RestAssured, TestNG, Allure, Maven");

            // Properties.store escapes spaces in keys ("Base\ URL"), which Allure's parser needs
            try (Writer writer = Files.newBufferedWriter(resultsDir.resolve("environment.properties"))) {
                environment.store(writer, null);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not write Allure environment.properties: " + e);
        }
    }
}
