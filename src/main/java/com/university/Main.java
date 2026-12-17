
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

import com.university.config.ApplicationConfig;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {

        //lab7
        ApplicationConfig config;
        try {
            String configPath = System.getProperty("app.config");
            if (configPath == null || configPath.isBlank()) {
                throw new IllegalArgumentException(
                        "Укажите путь к файлу через -Dapp.config");
            }
            config = ApplicationConfig.load(Path.of(configPath));
        } catch (IllegalArgumentException e) {
            log.error("Ошибка конфигурации: {}", e.getMessage());
            System.exit(1);
            return;
        }

        log.info("Загружена конфигурация окружения {}", config.getEnvironment());

        // Создаём реестр метрик Prometheus
        PrometheusMeterRegistry registry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        // Создаём объект для управления метриками
        UniMetrics metrics = new UniMetrics(registry);

        // Создаём зависимости приложения
        CourseRepository repository = new InMemoryCourseRepository();
        NotificationService notificationService =
                new ConsoleNotificationService();

        String adminToken = System.getenv("ENROLLMENT_ADMIN_TOKEN");
        // Передаём метрики в EnrollmentService
        EnrollmentService enrollmentService = new EnrollmentService(
                repository,
                notificationService,
                metrics,
                config.getMaxCoursesPerStudent(),
                adminToken
        );

        Course zinfCourse = new Course(
                1, "Защита информации", config.getMaxStudentsPerCourse());

        Course dbCourse = new Course(
                2, "Базы данных", config.getMaxStudentsPerCourse());

        repository.save(zinfCourse);
        repository.save(dbCourse);

        //lab7
        if (args.length == 1 && "--demo".equals(args[0])) {
            int exitCode = 0;
            try {
                runDemo(enrollmentService, config, zinfCourse, dbCourse, adminToken);
            } catch (RuntimeException e) {
                log.error("Демонстрация завершилась ошибкой", e);
                exitCode = 1;
            } finally {
                registry.close();
            }

            if (exitCode != 0) {
                System.exit(exitCode);
            }
            return;
        }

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
        Student stud7 = new Student(107, "Чарльз", "Бэббидж");

        try {
            enrollmentService.enrollStudent(stud7, 999);
        } catch (IllegalArgumentException e) {
            System.out.println("Ожидаемая ошибка: " + e.getMessage());
        }

        System.out.println("=== Experiment completed ===");


        System.out.println("\nСостояние курсов");
        repository.findAll().forEach(System.out::println);
    }

    private static void runDemo(
            EnrollmentService service, ApplicationConfig config, Course zinfCourse,
            Course dbCourse, String adminToken) {

        Student tesla = new Student(101, "Никола", "Тесла");
        Student musk = new Student(102, "Илон", "Маск");

        String expectedGroupError = config.getMaxStudentsPerCourse() == 1
                ? "заполнен" : null;
        String expectedLimitError = config.getMaxCoursesPerStudent() == 1
                ? "Достигнут лимит дисциплин" : null;

        checkEnrollment(service, tesla, zinfCourse, null);
        checkEnrollment(service, musk, zinfCourse, expectedGroupError);
        checkEnrollment(service, tesla, dbCourse, expectedLimitError);

        if (adminToken != null && !adminToken.isBlank()) {
            checkAdminCancellation(service, tesla, zinfCourse, adminToken);
        } else {
            log.info("Проверка административной отмены пропущена: ключ не задан");
        }

        log.info("ЛР 8 ПРОВЕРКА Демонстрация для окружения {} прошла успешно", config.getEnvironment());
    }

    private static void checkEnrollment(
            EnrollmentService service, Student student, Course course, String expectedError) {

        try {
            service.enrollStudent(student, course.getId());
        } catch (IllegalStateException e) {
            if (expectedError == null || !e.getMessage().contains(expectedError)) {
                throw e;
            }
            log.info("Ожидаемый отказ для {}: {}", student.getFullName(), e.getMessage());
            return;
        }

        if (expectedError != null) {
            throw new IllegalStateException(
                    "Ожидался отказ для " + student.getFullName()
                            + " на курсе " + course.getTitle() + " (" + expectedError + ")");
        }
    }

    private static void checkAdminCancellation(
            EnrollmentService service, Student student, Course course, String adminToken) {

        try {
            service.cancelEnrollmentAsAdmin(student, course.getId(), adminToken + "-wrong");
            throw new IllegalStateException("Отмена с неверным ключом неожиданно прошла");
        } catch (SecurityException e) {
            log.info("Отмена с неверным ключом отклонена");
        }

        if (!course.isStudentEnrolled(student)) {
            throw new IllegalStateException("После отказа запись должна была сохраниться");
        }

        service.cancelEnrollmentAsAdmin(student, course.getId(), adminToken);

        if (course.isStudentEnrolled(student)) {
            throw new IllegalStateException("После успешной отмены запись осталась");
        }
        log.info("Отмена с ключом администратора прошла");
    }
}