package com.university.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ApplicationConfig {

    private final String environment;
    private final int maxStudentsPerCourse;
    private final int maxCoursesPerStudent;

    private ApplicationConfig(
            String environment, int maxStudentsPerCourse, int maxCoursesPerStudent) {
        this.environment = environment;
        this.maxStudentsPerCourse = maxStudentsPerCourse;
        this.maxCoursesPerStudent = maxCoursesPerStudent;
    }

    public static ApplicationConfig load(Path path) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Не удалось прочитать файл конфигурации " + path, e);
        }

        String environment = required(properties, "app.environment");
        if (!"dev".equals(environment) && !"test".equals(environment)) {
            throw new IllegalArgumentException("app.environment должен быть dev или test");
        }

        return new ApplicationConfig(
                environment,
                positiveInt(properties, "university.max-students-per-course"),
                positiveInt(properties, "university.max-courses-per-student"));
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Отсутствует обязательный параметр " + key);
        }
        return value.trim();
    }

    private static int positiveInt(Properties properties, String key) {
        String value = required(properties, key);
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " должен быть целым числом", e);
        }

        if (number <= 0) {
            throw new IllegalArgumentException(key + " должен быть больше нуля");
        }
        return number;
    }

    public String getEnvironment() {
        return environment;
    }

    public int getMaxStudentsPerCourse() {
        return maxStudentsPerCourse;
    }

    public int getMaxCoursesPerStudent() {
        return maxCoursesPerStudent;
    }
}