package com.university;

import com.university.config.ApplicationConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationConfigTest {

    private static final String VALID_CONFIG = """
            app.environment=dev
            university.max-students-per-course=3
            university.max-courses-per-student=2
            """;

    @TempDir
    Path tempDir;

    @Test
    void shouldLoadEnvironmentAndBothLimits() throws IOException {
        ApplicationConfig config = ApplicationConfig.load(writeConfig(VALID_CONFIG));

        assertEquals("dev", config.getEnvironment());
        assertEquals(3, config.getMaxStudentsPerCourse());
        assertEquals(2, config.getMaxCoursesPerStudent());
    }

    @Test
    void shouldRejectMissingRequiredProperty() throws IOException {
        Path path = writeConfig(VALID_CONFIG.replace("university.max-courses-per-student=2", ""));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ApplicationConfig.load(path));

        assertTrue(exception.getMessage().contains("Отсутствует обязательный параметр"));
        assertTrue(exception.getMessage().contains("university.max-courses-per-student"));
    }

    @Test
    void shouldRejectNonNumericLimit() throws IOException {
        Path path = writeConfig(VALID_CONFIG.replace("university.max-students-per-course=3",
                "university.max-students-per-course=abc"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ApplicationConfig.load(path));

        assertTrue(exception.getMessage().contains("university.max-students-per-course"));
        assertTrue(exception.getMessage().contains("должен быть целым числом"));
    }

    @ParameterizedTest
    @CsvSource({
            "university.max-students-per-course, 3, 0",
            "university.max-students-per-course, 3, -1",
            "university.max-courses-per-student, 2, 0",
            "university.max-courses-per-student, 2, -1"
    })
    void shouldRejectNonPositiveLimits(String key, int validValue, int invalidValue) throws IOException {
        Path path = writeConfig(VALID_CONFIG.replace(key + "=" + validValue, key + "=" + invalidValue));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ApplicationConfig.load(path));

        assertTrue(exception.getMessage().contains(key));
        assertTrue(exception.getMessage().contains("должен быть больше нуля"));
    }

    @Test
    void shouldRejectUnknownEnvironment() throws IOException {
        Path path = writeConfig(VALID_CONFIG.replace("app.environment=dev", "app.environment=prod"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ApplicationConfig.load(path));

        assertTrue(exception.getMessage().contains("app.environment"));
        assertTrue(exception.getMessage().contains("dev или test"));
    }

    @Test
    void shouldRejectMissingFile() {
        Path missingFile = tempDir.resolve("missing.properties");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> ApplicationConfig.load(missingFile));

        assertTrue(exception.getMessage().contains("Не удалось прочитать файл конфигурации"));
        assertTrue(exception.getMessage().contains(missingFile.toString()));
    }

    private Path writeConfig(String content) throws IOException {
        return Files.writeString(tempDir.resolve("application.properties"), content);
    }
}
