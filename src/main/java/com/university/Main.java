
package com.university;

import com.university.model.Course;
import com.university.model.Student;
import com.university.repository.CourseRepository;
import com.university.repository.InMemoryCourseRepository;
import com.university.service.ConsoleNotificationService;
import com.university.service.EnrollmentService;
import com.university.service.NotificationService;

import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public class Main {

    public static void main(String[] args) {

        // Создаём реестр метрик Prometheus
        PrometheusMeterRegistry registry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        // Создаём объект для управления метриками
        UniMetrics metrics = new UniMetrics(registry);

        // Запускаем HTTP-сервер для предоставления метрик
        MetricsServer metricsServer;

        try {
            metricsServer = new MetricsServer(registry);
            metricsServer.start();
        } catch (Exception e) {
            System.err.println("Не удалось запустить сервер метрик: "
                    + e.getMessage());
            registry.close();
            return;
        }

        // Создаём зависимости приложения
        CourseRepository repository = new InMemoryCourseRepository();
        NotificationService notificationService =
                new ConsoleNotificationService();

        // Передаём метрики в EnrollmentService
        EnrollmentService enrollmentService =
                new EnrollmentService(
                        repository,
                        notificationService,
                        metrics
                );

        // Создаём дисциплины
        Course zinfCourse = new Course(1, "Защита информации", 3);
        Course dbCourse = new Course(2, "Базы данных", 2);

        repository.save(zinfCourse);
        repository.save(dbCourse);

        // Создаём студентов
        Student stud1 = new Student(101, "Никола", "Тесла");
        Student stud2 = new Student(102, "Илон", "Маск");
        Student stud3 = new Student(103, "Себастьян", "Паскаль");

        // Успешные записи
        enrollmentService.enrollStudent(stud1, 1);
        enrollmentService.enrollStudent(stud2, 1);

        // Попытка повторной записи
        try {
            enrollmentService.enrollStudent(stud1, 1);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }

        // Ещё одна успешная запись
        enrollmentService.enrollStudent(stud3, 1);

        // Попытка записи на заполненный курс
        Student stud4 = new Student(104, "Исаак", "Ньютон");

        try {
            enrollmentService.enrollStudent(stud4, 1);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }


        // PART 9: EXPERIMENT WITH MONITORING

        System.out.println("\n=== PART 9: Monitoring Experiment ===");

        // Две успешные операции записи на второй курс
        Student stud5 = new Student(105, "Александр", "Попов");
        Student stud6 = new Student(106, "Алан", "Тьюринг");

        enrollmentService.enrollStudent(stud5, 2);
        enrollmentService.enrollStudent(stud6, 2);

        // Попытка записи на несуществующий курс
        Student stud7 = new Student(108, "Чарльз", "Бэббидж");

        try {
            enrollmentService.enrollStudent(stud7, 999);
        } catch (IllegalArgumentException e) {
            System.out.println("Ожидаемая ошибка: " + e.getMessage());
        }

        System.out.println("=== Experiment completed ===");


        System.out.println("\nСостояние курсов");
        repository.findAll().forEach(System.out::println);
    }
}