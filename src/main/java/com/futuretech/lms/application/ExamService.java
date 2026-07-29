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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
@Transactional
public class ExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamService.class);

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final ApplicationEventPublisher eventPublisher;

    public ExamService(ExamRepository examRepository,
                       ExamQuestionRepository examQuestionRepository,
                       ExamAttemptRepository examAttemptRepository,
                       ExamAnswerRepository examAnswerRepository,
                       CourseAssignmentRepository courseAssignmentRepository,
                       AcademicsService academicsService,
                       StudentService studentService,
                       AttendanceService attendanceService,
                       ApplicationEventPublisher eventPublisher) {
        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.eventPublisher = eventPublisher;
    }

    public List<Exam> getActiveExams(UUID subjectId) {
        List<CourseAssignment> assignments = courseAssignmentRepository.findBySubjectId(subjectId);
        List<Exam> allExams = new ArrayList<>();
        for (CourseAssignment ca : assignments) {
            if (ca.isActive()) {
                allExams.addAll(examRepository.findByCourseAssignmentIdAndActiveTrue(ca.getId()));
            }
        }
        return allExams;
    }

    public ExamAttempt startExam(UUID studentId, UUID examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found"));
        log.info("Starting exam '{}' for student {}", exam.getTitle(), studentDisplay(studentId));
        Optional<ExamAttempt> existing = examAttemptRepository.findByStudentIdAndExamId(studentId, examId);
        if (existing.isPresent()) {
            return existing.get();
        }

        double attendancePct = attendanceService.getAttendancePercentage(studentId, exam.getCourseAssignmentId());
        if (attendancePct < 75.0) {
            throw new IllegalStateException(
                    "Insufficient attendance (" + String.format("%.1f", attendancePct)
                    + "%). Minimum 75% attendance required to sit for exams.");
        }

        ExamAttempt attempt = ExamAttempt.builder()
                .studentId(studentId)
                .examId(examId)
                .startedAt(LocalDateTime.now())
                .status("STARTED")
                .build();
        return examAttemptRepository.save(attempt);
    }

    public void submitExamAnswers(UUID studentId, UUID examId, Map<UUID, String> mcqAnswers, Map<UUID, String> descAnswers) {
        String title = examRepository.findById(examId).map(Exam::getTitle).orElse(examId.toString());
        log.info("Submitting exam '{}' answers for student {} (mcq={}, desc={})", title, studentDisplay(studentId), mcqAnswers.size(), descAnswers.size());
        ExamAttempt attempt = examAttemptRepository.findByStudentIdAndExamId(studentId, examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam attempt not found"));

        if (!"STARTED".equals(attempt.getStatus())) {
            return;
        }

        List<ExamQuestion> questions = examQuestionRepository.findByExamId(examId);
        BigDecimal autoScore = BigDecimal.ZERO;

        for (ExamQuestion question : questions) {
            ExamAnswer answer = ExamAnswer.builder()
                    .examAttemptId(attempt.getId())
                    .questionId(question.getId())
                    .build();

            if ("MCQ".equalsIgnoreCase(question.getQuestionType())) {
                String choice = mcqAnswers.get(question.getId());
                answer.setSelectedOption(choice);
                if (choice != null && choice.trim().equalsIgnoreCase(question.getCorrectOption().trim())) {
                    BigDecimal questionMarks = question.getMarks() != null ? question.getMarks() : BigDecimal.TEN;
                    answer.setMarksObtained(questionMarks);
                    autoScore = autoScore.add(questionMarks);
                } else {
                    answer.setMarksObtained(BigDecimal.ZERO);
                }
                answer.setGraded(true);
            } else {
                String desc = descAnswers.get(question.getId());
                answer.setDescriptiveAnswer(desc);
                answer.setGraded(false);
            }
            examAnswerRepository.save(answer);
        }

        boolean hasDescriptive = questions.stream().anyMatch(q -> "DESCRIPTIVE".equalsIgnoreCase(q.getQuestionType()));
        if (!hasDescriptive) {
            attempt.setScore(autoScore);
            attempt.setStatus("EVALUATED");
            attempt.setGradedAt(LocalDateTime.now());
        } else {
            attempt.setStatus("SUBMITTED");
        }

        attempt.setSubmittedAt(LocalDateTime.now());
        examAttemptRepository.save(attempt);

        try {
            Exam exam = examRepository.findById(examId).orElse(null);
            if (exam != null) {
                CourseAssignment ca = courseAssignmentRepository.findById(exam.getCourseAssignmentId()).orElse(null);
                if (ca != null && ca.getLecturer() != null) {
                    String statusNote = hasDescriptive ? " (descriptive answers pending grading)" : "";
                    eventPublisher.publishEvent(new NotificationEvent(
                        ca.getLecturer().getUserId(),
                        "Exam Submitted: " + exam.getTitle(),
                        "Student submitted the \"" + exam.getExamType() + "\" exam for evaluation." + statusNote,
                        NotificationType.LMS,
                        "/lecturer/dashboard",
                        "EXAM_ATTEMPT",
                        attempt.getId()
                    ));
                }
            }
        } catch (Exception ignored) {
            log.warn("Failed to send exam submission notification for exam {} student {}", examId, studentDisplay(studentId), ignored);
        }
    }

    public Exam createExam(UUID courseAssignmentId, String examType, String title,
                            String description, int timeLimitMinutes, BigDecimal maxMarks,
                            LocalDate examDate, LocalTime startTime, String location) {
        log.info("Creating exam '{}' type {} for courseAssignment {} maxMarks {}", title, examType, courseAssignmentId, maxMarks);
        Exam exam = Exam.builder()
                .courseAssignmentId(courseAssignmentId)
                .examType(examType)
                .title(title)
                .description(description)
                .timeLimitMinutes(timeLimitMinutes)
                .maxMarks(maxMarks)
                .examDate(examDate)
                .startTime(startTime)
                .location(location)
                .active(false)
                .createdAt(LocalDateTime.now())
                .build();
        return examRepository.save(exam);
    }

    public ExamQuestion addQuestionToExam(UUID examId, String questionText, String questionType,
                                           String optionA, String optionB, String optionC,
                                           String optionD, String correctOption, BigDecimal marks) {
        log.info("Adding {} question to exam {} marks {}", questionType, examId, marks);
        ExamQuestion question = ExamQuestion.builder()
                .examId(examId)
                .questionText(questionText)
                .questionType(questionType)
                .optionA(optionA)
                .optionB(optionB)
                .optionC(optionC)
                .optionD(optionD)
                .correctOption(correctOption)
                .marks(marks)
                .build();
        return examQuestionRepository.save(question);
    }

    public Exam activateExam(UUID examId) {
        log.info("Activating exam {}", examId);
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
        exam.setActive(true);

        Optional<CourseAssignment> caOpt = courseAssignmentRepository.findById(exam.getCourseAssignmentId());
        if (caOpt.isPresent()) {
            Subject subject = getSubjectByIdSafe(caOpt.get().getSubjectId());
            List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(caOpt.get().getSubjectId());
            String subjectName = subject != null ? subject.getSubjectName() : "Course";
            String link = "/student/lms/course/" + caOpt.get().getSubjectId() + "/exam/" + examId;
            for (UUID studentId : studentIds) {
                try {
                    Student student = studentService.getStudentById(studentId);
                    eventPublisher.publishEvent(new NotificationEvent(
                            student.getUserId(),
                            "Exam Now Available: " + exam.getTitle(),
                            "The " + exam.getExamType() + " exam for " + subjectName
                                    + " is now open. You have " + exam.getTimeLimitMinutes() + " minutes to complete it.",
                            NotificationType.LMS, link, "EXAM", examId));
                } catch (Exception ignored) {
                    log.warn("Failed to send exam activation notification for exam {} student {}", examId, studentDisplay(studentId), ignored);
                }
            }
        }
        return examRepository.save(exam);
    }

    public List<Exam> getExamsByCourseAssignment(UUID courseAssignmentId) {
        return examRepository.findByCourseAssignmentId(courseAssignmentId);
    }

    public Exam getExamById(UUID examId) {
        return examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
    }

    public List<ExamAttempt> getSubmissionsForExam(UUID examId) {
        return examAttemptRepository.findByExamId(examId);
    }

    public ExamAttempt gradeExamAttemptQuestion(UUID examAttemptId, UUID questionId, BigDecimal score, UUID lecturerId) {
        log.info("Grading exam attempt {} question {} with score {} by lecturer {}", examAttemptId, questionId, score, lecturerId);
        ExamAttempt attempt = examAttemptRepository.findById(examAttemptId)
                .orElseThrow(() -> new IllegalArgumentException("Exam attempt not found: " + examAttemptId));

        ExamAnswer answer = examAnswerRepository.findByExamAttemptIdAndQuestionId(examAttemptId, questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question answer not found inside attempt"));

        answer.setMarksObtained(score);
        answer.setGraded(true);
        examAnswerRepository.save(answer);

        List<ExamAnswer> allAnswers = examAnswerRepository.findByExamAttemptId(examAttemptId);
        boolean allGraded = allAnswers.stream().allMatch(ExamAnswer::isGraded);

        if (allGraded) {
            BigDecimal totalScore = allAnswers.stream()
                    .map(ans -> ans.getMarksObtained() != null ? ans.getMarksObtained() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            attempt.setScore(totalScore);
            attempt.setStatus("EVALUATED");
            attempt.setGradedBy(lecturerId);
            attempt.setGradedAt(LocalDateTime.now());
        }

        return examAttemptRepository.save(attempt);
    }

    public void updateExam(UUID examId, String examType, String title,
                            String description, int timeLimitMinutes, BigDecimal maxMarks,
                            LocalDate examDate, LocalTime startTime, String location) {
        log.info("Updating exam {} title '{}'", examId, title);
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
        exam.setExamType(examType);
        exam.setTitle(title);
        exam.setDescription(description);
        exam.setTimeLimitMinutes(timeLimitMinutes);
        exam.setMaxMarks(maxMarks);
        exam.setExamDate(examDate);
        exam.setStartTime(startTime);
        exam.setLocation(location);
        examRepository.save(exam);
    }

    public void deleteExam(UUID examId) {
        log.info("Deleting exam {}", examId);
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
        List<ExamAttempt> attempts = examAttemptRepository.findByExamId(examId);
        if (!attempts.isEmpty()) {
            throw new IllegalStateException("Cannot delete exam: " + attempts.size()
                    + " student(s) have already attempted it.");
        }
        examQuestionRepository.deleteAll(examQuestionRepository.findByExamId(examId));
        examRepository.delete(exam);
    }

    public Map<UUID, ExamAttempt> getExamAttemptMap(UUID studentId, List<Exam> exams) {
        Map<UUID, ExamAttempt> map = new HashMap<>();
        for (Exam e : exams) {
            examAttemptRepository.findByStudentIdAndExamId(studentId, e.getId())
                    .ifPresent(attempt -> map.put(e.getId(), attempt));
        }
        return map;
    }

    public List<Map<String, Object>> getExamBreakdown(UUID examAttemptId) {
        List<ExamAnswer> answers = examAnswerRepository.findByExamAttemptId(examAttemptId);
        List<Map<String, Object>> breakdown = new ArrayList<>();
        for (ExamAnswer a : answers) {
            Map<String, Object> row = new HashMap<>();
            ExamQuestion q = examQuestionRepository.findById(a.getQuestionId()).orElse(null);
            if (q != null) {
                row.put("question", q.getQuestionText());
                row.put("correctOption", q.getCorrectOption());
                row.put("marks", q.getMarks());
                row.put("questionType", q.getQuestionType());
            }
            row.put("selectedOption", a.getSelectedOption());
            row.put("marksObtained", a.getMarksObtained());
            row.put("descriptiveAnswer", a.getDescriptiveAnswer());
            breakdown.add(row);
        }
        return breakdown;
    }

    Map<String, Object> buildExamReport(UUID studentId, UUID caId, String examType) {
        Optional<Exam> examOpt = examRepository.findByCourseAssignmentIdAndExamType(caId, examType);
        if (examOpt.isEmpty()) return null;
        Map<String, Object> exam = new LinkedHashMap<>();
        exam.put("title", examOpt.get().getTitle());
        exam.put("maxMarks", examOpt.get().getMaxMarks());
        Optional<ExamAttempt> att = examAttemptRepository.findByStudentIdAndExamId(studentId, examOpt.get().getId());
        if (att.isPresent()) {
            exam.put("score", att.get().getScore());
            exam.put("status", att.get().getStatus());
        } else {
            exam.put("score", null);
            exam.put("status", "NOT_ATTEMPTED");
        }
        return exam;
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
