package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Subject;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.*;
import com.futuretech.lms.infrastructure.persistence.*;
import com.futuretech.notification.application.event.NotificationEvent;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class QuizService {

    private static final Logger log = LoggerFactory.getLogger(QuizService.class);

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizAnswerRepository quizAnswerRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final ApplicationEventPublisher eventPublisher;

    public QuizService(QuizRepository quizRepository,
                       QuizQuestionRepository quizQuestionRepository,
                       QuizAttemptRepository quizAttemptRepository,
                       QuizAnswerRepository quizAnswerRepository,
                       CourseAssignmentRepository courseAssignmentRepository,
                       AcademicsService academicsService,
                       StudentService studentService,
                       ApplicationEventPublisher eventPublisher) {
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizAnswerRepository = quizAnswerRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.eventPublisher = eventPublisher;
    }

    public List<Quiz> getActiveQuizzes(UUID subjectId) {
        List<CourseAssignment> assignments = courseAssignmentRepository.findBySubjectId(subjectId);
        List<Quiz> allQuizzes = new ArrayList<>();
        for (CourseAssignment ca : assignments) {
            if (ca.isActive()) {
                allQuizzes.addAll(quizRepository.findByCourseAssignmentIdAndActiveTrue(ca.getId()));
            }
        }
        return allQuizzes;
    }

    public QuizAttempt startQuiz(UUID studentId, UUID quizId) {
        String title = quizRepository.findById(quizId).map(Quiz::getTitle).orElse(quizId.toString());
        log.info("Starting quiz '{}' for student {}", title, studentDisplay(studentId));
        Optional<QuizAttempt> existing = quizAttemptRepository.findByStudentIdAndQuizId(studentId, quizId);
        if (existing.isPresent()) {
            return existing.get();
        }

        QuizAttempt attempt = QuizAttempt.builder()
                .studentId(studentId)
                .quizId(quizId)
                .startedAt(LocalDateTime.now())
                .status("STARTED")
                .build();
        return quizAttemptRepository.save(attempt);
    }

    public void submitQuizAnswers(UUID studentId, UUID quizId, Map<UUID, String> answers) {
        String title = quizRepository.findById(quizId).map(Quiz::getTitle).orElse(quizId.toString());
        log.info("Submitting quiz '{}' answers for student {} ({} answers)", title, studentDisplay(studentId), answers.size());
        QuizAttempt attempt = quizAttemptRepository.findByStudentIdAndQuizId(studentId, quizId)
                .orElseThrow(() -> new IllegalArgumentException("Attempt not found for quiz: " + quizId));

        if ("COMPLETED".equals(attempt.getStatus())) {
            return;
        }

        List<QuizQuestion> questions = quizQuestionRepository.findByQuizId(quizId);
        BigDecimal obtainedMarks = BigDecimal.ZERO;

        for (QuizQuestion question : questions) {
            String studentChoice = answers.get(question.getId());
            boolean isCorrect = studentChoice != null && studentChoice.trim().equalsIgnoreCase(question.getCorrectOption().trim());
            BigDecimal questionMarks = question.getMarks() != null ? question.getMarks() : BigDecimal.ONE;

            if (isCorrect) {
                obtainedMarks = obtainedMarks.add(questionMarks);
            }

            QuizAnswer answer = QuizAnswer.builder()
                    .quizAttemptId(attempt.getId())
                    .questionId(question.getId())
                    .selectedOption(studentChoice)
                    .isCorrect(isCorrect)
                    .marksObtained(isCorrect ? questionMarks : BigDecimal.ZERO)
                    .build();
            quizAnswerRepository.save(answer);
        }

        attempt.setScore(obtainedMarks);
        attempt.setStatus("COMPLETED");
        attempt.setSubmittedAt(LocalDateTime.now());
        quizAttemptRepository.save(attempt);

        eventPublisher.publishEvent(new NotificationEvent(
            studentId,
            "Quiz Completed",
            "You scored " + obtainedMarks + " on the quiz.",
            NotificationType.LMS,
            "/student/lms/dashboard",
            "QUIZ",
            quizId
        ));

        try {
            Quiz quiz = quizRepository.findById(quizId).orElse(null);
            if (quiz != null) {
                CourseAssignment ca = courseAssignmentRepository.findById(quiz.getCourseAssignmentId()).orElse(null);
                if (ca != null && ca.getLecturer() != null) {
                    eventPublisher.publishEvent(new NotificationEvent(
                        ca.getLecturer().getUserId(),
                        "Quiz Completed: " + quiz.getTitle(),
                        "Student scored " + obtainedMarks + "/" + quiz.getMaxMarks() + " on \"" + quiz.getTitle() + "\".",
                        NotificationType.LMS,
                        "/lecturer/dashboard",
                        "QUIZ_ATTEMPT",
                        attempt.getId()
                    ));
                }
            }
        } catch (Exception ignored) {
            log.warn("Failed to send quiz completion notification for quiz {} student {}", quizId, studentDisplay(studentId), ignored);
        }
    }

    public void createQuiz(UUID courseAssignmentId, String title, String description,
                            int timeLimitMinutes, BigDecimal maxMarks) {
        log.info("Creating quiz '{}' for courseAssignment {} maxMarks {}", title, courseAssignmentId, maxMarks);
        Quiz quiz = Quiz.builder()
                .courseAssignmentId(courseAssignmentId)
                .title(title)
                .description(description)
                .timeLimitMinutes(timeLimitMinutes)
                .maxMarks(maxMarks)
                .active(false)
                .build();
        quiz = quizRepository.save(quiz);

        Optional<CourseAssignment> caOpt = courseAssignmentRepository.findById(courseAssignmentId);
        if (caOpt.isPresent()) {
            Subject subject = getSubjectByIdSafe(caOpt.get().getSubjectId());
            List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(caOpt.get().getSubjectId());
            String subjectName = subject != null ? subject.getSubjectName() : "Course";
            String link = "/student/lms/course/" + caOpt.get().getSubjectId() + "/quiz/" + quiz.getId();
            for (UUID studentId : studentIds) {
                try {
                    Student student = studentService.getStudentById(studentId);
                    eventPublisher.publishEvent(new NotificationEvent(
                            student.getUserId(),
                            "New Quiz Scheduled: " + quiz.getTitle(),
                            "A new quiz \"" + quiz.getTitle() + "\" for " + subjectName
                                    + " has been scheduled. It will be available once activated.",
                            NotificationType.LMS, link, "QUIZ", quiz.getId()));
                } catch (Exception ignored) {
                    log.warn("Failed to send quiz scheduled notification for quiz {} student {}", quiz.getId(), studentDisplay(studentId), ignored);
                }
            }
        }
    }

    public void addQuestionToQuiz(UUID quizId, String questionText,
                                   String optionA, String optionB, String optionC,
                                   String optionD, String correctOption, BigDecimal marks) {
        log.info("Adding question to quiz {} marks {}", quizId, marks);
        QuizQuestion question = QuizQuestion.builder()
                .quizId(quizId)
                .questionText(questionText)
                .optionA(optionA)
                .optionB(optionB)
                .optionC(optionC)
                .optionD(optionD)
                .correctOption(correctOption)
                .marks(marks)
                .build();
        quizQuestionRepository.save(question);
    }

    public void activateQuiz(UUID quizId) {
        log.info("Activating quiz {}", quizId);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found: " + quizId));
        quiz.setActive(true);
        quizRepository.save(quiz);

        Optional<CourseAssignment> caOpt = courseAssignmentRepository.findById(quiz.getCourseAssignmentId());
        if (caOpt.isPresent()) {
            Subject subject = getSubjectByIdSafe(caOpt.get().getSubjectId());
            List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(caOpt.get().getSubjectId());
            String subjectName = subject != null ? subject.getSubjectName() : "Course";
            String link = "/student/lms/course/" + caOpt.get().getSubjectId() + "/quiz/" + quizId;
            for (UUID studentId : studentIds) {
                try {
                    Student student = studentService.getStudentById(studentId);
                    eventPublisher.publishEvent(new NotificationEvent(
                            student.getUserId(),
                            "Quiz Now Available: " + quiz.getTitle(),
                            "The quiz \"" + quiz.getTitle() + "\" for " + subjectName
                                    + " is now open. You have " + quiz.getTimeLimitMinutes() + " minutes to complete it.",
                            NotificationType.LMS, link, "QUIZ", quizId));
                } catch (Exception ignored) {
                    log.warn("Failed to send quiz activation notification for quiz {} student {}", quizId, studentDisplay(studentId), ignored);
                }
            }
        }
    }

    public List<Quiz> getQuizzesByCourseAssignment(UUID courseAssignmentId) {
        return quizRepository.findByCourseAssignmentId(courseAssignmentId);
    }

    public void updateQuiz(UUID quizId, String title, String description,
                            int timeLimitMinutes, BigDecimal maxMarks) {
        log.info("Updating quiz {} title '{}'", quizId, title);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found: " + quizId));
        quiz.setTitle(title);
        quiz.setDescription(description);
        quiz.setTimeLimitMinutes(timeLimitMinutes);
        quiz.setMaxMarks(maxMarks);
        quizRepository.save(quiz);
    }

    public void deleteQuiz(UUID quizId) {
        log.info("Deleting quiz {}", quizId);
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new IllegalArgumentException("Quiz not found: " + quizId));
        List<QuizAttempt> attempts = quizAttemptRepository.findByQuizId(quizId);
        if (!attempts.isEmpty()) {
            throw new IllegalStateException("Cannot delete quiz: " + attempts.size()
                    + " student(s) have already attempted it.");
        }
        quizQuestionRepository.deleteAll(quizQuestionRepository.findByQuizId(quizId));
        quizRepository.delete(quiz);
    }

    public Map<UUID, QuizAttempt> getQuizAttemptMap(UUID studentId, List<Quiz> quizzes) {
        Map<UUID, QuizAttempt> map = new HashMap<>();
        for (Quiz q : quizzes) {
            quizAttemptRepository.findByStudentIdAndQuizId(studentId, q.getId())
                    .ifPresent(attempt -> map.put(q.getId(), attempt));
        }
        return map;
    }

    public List<Map<String, Object>> getQuizBreakdown(UUID quizAttemptId) {
        List<QuizAnswer> answers = quizAnswerRepository.findByQuizAttemptId(quizAttemptId);
        List<Map<String, Object>> breakdown = new ArrayList<>();
        for (QuizAnswer a : answers) {
            Map<String, Object> row = new HashMap<>();
            QuizQuestion q = quizQuestionRepository.findById(a.getQuestionId()).orElse(null);
            if (q != null) {
                row.put("question", q.getQuestionText());
                row.put("correctOption", q.getCorrectOption());
            }
            row.put("selectedOption", a.getSelectedOption());
            row.put("isCorrect", a.isCorrect());
            row.put("marksObtained", a.getMarksObtained());
            breakdown.add(row);
        }
        return breakdown;
    }

    private Subject getSubjectByIdSafe(UUID subjectId) {
        try {
            return academicsService.getSubjectById(subjectId);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String studentDisplay(UUID studentId) {
        try {
            Student s = studentService.getStudentById(studentId);
            return s.getName() + " (" + s.getRollNumber() + ")";
        } catch (Exception e) {
            return studentId.toString();
        }
    }
}
