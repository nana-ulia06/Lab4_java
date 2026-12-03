package com.university;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

public class UniMetrics {
    private final Counter enrollmentAttempts;
    private final Counter enrollmentSuccess;
    private final Counter duplicateAttempts;
    private final Counter enrollmentErrors;

    public UniMetrics(MeterRegistry registry) {
        enrollmentAttempts = Counter.builder("university_enrollment_attempts_total")
                .description("Общее количество попыток записи студентов на дисциплины")
                .register(registry);

        enrollmentSuccess = Counter.builder("university_enrollment_success_total")
                .description("Количество успешных записей студентов")
                .register(registry);

        duplicateAttempts = Counter.builder("university_enrollment_duplicate_total")
                .description("Количество попыток повторной записи студентов")
                .register(registry);

        enrollmentErrors = Counter.builder("university_enrollment_errors_total")
                .description("Количество неудачных попыток записи по другим причинам")
                .register(registry);
    }

    public void incrementAttempts() {
        enrollmentAttempts.increment();
    }

    public void incrementSuccess() {
        enrollmentSuccess.increment();
    }

    public void incrementDuplicates() {
        duplicateAttempts.increment();
    }

    public void incrementErrors() {
        enrollmentErrors.increment();
    }
}
