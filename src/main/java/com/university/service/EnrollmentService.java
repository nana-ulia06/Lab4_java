package com.university.service;

import com.university.UniMetrics;
import com.university.model.Course;
import com.university.model.Enrollment;
import com.university.model.Student;
import com.university.repository.CourseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnrollmentService {

    private static final Logger log =
            LoggerFactory.getLogger(EnrollmentService.class);

    private final CourseRepository courseRepository;
    private final NotificationService notificationService;
    private final UniMetrics metrics;

    private final int maxCoursesPerStudent;
    private final String adminToken;

    public EnrollmentService(
            CourseRepository courseRepository,
            NotificationService notificationService,
            UniMetrics metrics,
            int maxCoursesPerStudent,
            String adminToken) {

        this.courseRepository = courseRepository;
        this.notificationService = notificationService;
        this.metrics = metrics;
        this.maxCoursesPerStudent = maxCoursesPerStudent;
        this.adminToken = adminToken;
    }

    /**
     * Записывает студента на курс.
     *
     * @throws IllegalArgumentException если курс не найден
     * @throws IllegalStateException если студент уже записан
     *                               или курс заполнен
     */
    public Enrollment enrollStudent(Student student, int courseId) {

        // Учитываем каждую попытку записи
        metrics.incrementAttempts();

        log.info("Запрос на запись студента '{}' на курс с id={}",
                student.getFullName(), courseId);

        Course course;

        try {
            course = courseRepository.findById(courseId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Курс с id=" + courseId + " не найден"));
        } catch (IllegalArgumentException e) {
            metrics.incrementErrors();
            log.error("Ошибка записи: {}", e.getMessage());
            throw e;
        }

        // Проверяем повторную запись
        if (course.isStudentEnrolled(student)) {

            metrics.incrementDuplicates();

            String msg = "Студент " + student.getFullName()
                    + " уже записан на курс '" + course.getTitle() + "'";

            log.warn("Попытка повторной записи: {}", msg);

            notificationService.notify(msg);
            throw new IllegalStateException(msg);
        }

        // Проверяем наличие свободных мест
        if (course.isFull()) {

            metrics.incrementErrors();

            String msg = "Курс '" + course.getTitle() + "' заполнен";

            log.warn("Попытка записи на заполненный курс: {}", msg);

            notificationService.notify(msg);
            throw new IllegalStateException(msg);
        }

        //lab7
        long enrolledCourseCount = courseRepository.findAll().stream()
                .filter(existingCourse -> existingCourse.isStudentEnrolled(student))
                .count();

        if (enrolledCourseCount >= maxCoursesPerStudent) {
            metrics.incrementErrors();

            String message = "Достигнут лимит дисциплин для студента "
                    + student.getFullName() + " (" + maxCoursesPerStudent + ")";

            log.warn("Отказ в записи: {}", message);
            notificationService.notify(message);
            throw new IllegalStateException(message);
        }
        //lab7

        // Выполняем запись
        course.addStudent(student);
        courseRepository.save(course);

        Enrollment enrollment = new Enrollment(student, course);

        // Учитываем успешную запись
        metrics.incrementSuccess();

        log.info("Студент '{}' успешно записан на курс '{}'",
                student.getFullName(), course.getTitle());

        notificationService.notify(
                "Студент " + student.getFullName()
                        + " записан на курс '" + course.getTitle() + "'");

        return enrollment;
    }

    public void cancelEnrollmentAsAdmin(Student student, int courseId, String providedToken) {
        if (adminToken == null || adminToken.isBlank() || !adminToken.equals(providedToken)) {
            throw new SecurityException("Отмена записи отклонена: неверный ключ администратора");
        }

        cancelEnrollment(student, courseId);
    }

    public void cancelEnrollment(Student student, int courseId) {

        log.info("Запрос на отмену записи студента '{}' с курса с id={}",
                student.getFullName(), courseId);

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> {
                    log.error("Ошибка при отмене: Курс с id={} не найден",
                            courseId);
                    return new IllegalArgumentException(
                            "Курс с id=" + courseId + " не найден");
                });

        if (!course.isStudentEnrolled(student)) {

            log.warn("Студент '{}' не записан на курс '{}'. Отмена невозможна.",
                    student.getFullName(), course.getTitle());

            throw new IllegalStateException(
                    "Студент не записан на курс");
        }

        course.removeStudent(student);
        courseRepository.save(course);

        log.info("Запись студента '{}' на курс '{}' успешно отменена",
                student.getFullName(), course.getTitle());

        notificationService.notify(
                "Запись студента " + student.getFullName()
                        + " на курс '" + course.getTitle() + "' отменена");
    }
}