package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.finance.infrastructure.persistence.FeeInvoiceRepository;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.*;
import com.futuretech.lms.infrastructure.persistence.*;
import com.futuretech.notification.application.event.NotificationEvent;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@Transactional
public class LmsService {

    private static final Logger log = LoggerFactory.getLogger(LmsService.class);

    private final LectureRepository lectureRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizAnswerRepository quizAnswerRepository;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final TranscriptService transcriptService;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final CourseResultRepository courseResultRepository;
    private final ApplicationEventPublisher eventPublisher;

    public LmsService(LectureRepository lectureRepository,
                      AssignmentRepository assignmentRepository,
                      AssignmentSubmissionRepository assignmentSubmissionRepository,
                      QuizRepository quizRepository,
                      QuizQuestionRepository quizQuestionRepository,
                       QuizAttemptRepository quizAttemptRepository,
                       QuizAnswerRepository quizAnswerRepository,
                       ExamRepository examRepository,
                       ExamQuestionRepository examQuestionRepository,
                      ExamAttemptRepository examAttemptRepository,
                      ExamAnswerRepository examAnswerRepository,
                      CourseAssignmentRepository courseAssignmentRepository,
                      AcademicsService academicsService,
                      StudentService studentService,
                       AttendanceService attendanceService,
                       TranscriptService transcriptService,
                       FeeInvoiceRepository feeInvoiceRepository,
                       CourseResultRepository courseResultRepository,
                        ApplicationEventPublisher eventPublisher) {
        this.lectureRepository = lectureRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentSubmissionRepository = assignmentSubmissionRepository;
        this.quizRepository = quizRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizAnswerRepository = quizAnswerRepository;
        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.transcriptService = transcriptService;
        this.feeInvoiceRepository = feeInvoiceRepository;
        this.courseResultRepository = courseResultRepository;
        this.eventPublisher = eventPublisher;
    }

    // --- Helpers ---

    private Map<String, Object> buildExamReport(UUID studentId, UUID caId, String examType) {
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

    // --- Student Active Course Retrieval ---
    
    public List<Subject> getStudentActiveCourses(UUID studentId) {
        Student student = studentService.getStudentById(studentId);
        if (student == null) return Collections.emptyList();

        // First: enrollment-based subjects (the student's chosen subjects)
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
        Set<Subject> activeSubjects = new HashSet<>();
        for (Enrollment enrollment : enrollments) {
            if ("ACTIVE".equalsIgnoreCase(enrollment.getStatus().name())
                    || "SUBJECTS_CONFIRMED".equalsIgnoreCase(enrollment.getStatus().name())
                    || "INVOICE_GENERATED".equalsIgnoreCase(enrollment.getStatus().name())) {
                try {
                    Set<Subject> subjects = enrollment.getSubjects();
                    if (subjects != null) activeSubjects.addAll(subjects);
                } catch (Exception ignored) {
                    log.warn("Failed to get subjects from enrollment", ignored);
                }
            }
        }
        if (!activeSubjects.isEmpty()) {
            return new ArrayList<>(activeSubjects);
        }

        // Fallback: program+semester for students without enrollment subjects yet
        int currentSemester = student.getEntrySemester() != null ? student.getEntrySemester() : 1;
        if (student.getAdmittedProgramId() != null) {
            try {
                return academicsService.getSubjectsByProgramAndSemester(
                        student.getAdmittedProgramId(), currentSemester);
            } catch (Exception ignored) {
                log.warn("Failed to load subjects by program and semester", ignored);
            }
        }
        return Collections.emptyList();
    }

    public boolean hasUnpaidSemesterFee(UUID studentId, int semester) {
        List<com.futuretech.finance.domain.FeeInvoice> invoices =
                feeInvoiceRepository.findByStudentIdAndSemesterNumber(studentId, semester);
        return invoices.stream().anyMatch(inv -> !"PAID".equals(inv.getPaymentStatus()));
    }

    public Map<String, Object> getStudentPerformanceReport(UUID studentId) {
        Student student = studentService.getStudentById(studentId);
        if (student == null) return Collections.emptyMap();

        List<Subject> activeCourses = getStudentActiveCourses(studentId);
        List<Map<String, Object>> subjectReports = new ArrayList<>();

        for (Subject subject : activeCourses) {
            Map<String, Object> report = new LinkedHashMap<>();
            report.put("subject", subject);

            List<CourseAssignment> cas = getActiveCourseAssignments(subject.getId());
            if (cas.isEmpty()) {
                subjectReports.add(report);
                continue;
            }
            UUID caId = cas.get(0).getId();

            // Attendance
            report.put("attendance", attendanceService.getStudentAttendanceSummary(studentId, caId));

            // Quizzes
            List<Map<String, Object>> quizList = new ArrayList<>();
            List<Quiz> quizzes = quizRepository.findByCourseAssignmentIdAndActiveTrue(caId);
            for (Quiz q : quizzes) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("title", q.getTitle());
                item.put("maxMarks", q.getMaxMarks());
                Optional<QuizAttempt> attempt = quizAttemptRepository.findByStudentIdAndQuizId(studentId, q.getId());
                if (attempt.isPresent() && "COMPLETED".equals(attempt.get().getStatus())) {
                    item.put("score", attempt.get().getScore());
                    item.put("status", "COMPLETED");
                } else if (attempt.isPresent() && "STARTED".equals(attempt.get().getStatus())) {
                    item.put("score", null);
                    item.put("status", "STARTED");
                } else {
                    item.put("score", null);
                    item.put("status", "NOT_ATTEMPTED");
                }
                quizList.add(item);
            }
            report.put("quizzes", quizList);

            // Assignments
            List<Map<String, Object>> assignList = new ArrayList<>();
            List<Assignment> assignments = assignmentRepository.findByCourseAssignmentId(caId);
            for (Assignment a : assignments) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("title", a.getTitle());
                item.put("maxMarks", a.getMaxMarks());
                Optional<AssignmentSubmission> sub = assignmentSubmissionRepository
                        .findByStudentIdAndAssignmentId(studentId, a.getId());
                if (sub.isPresent()) {
                    item.put("marksObtained", sub.get().getMarksObtained());
                    item.put("status", sub.get().getStatus());
                } else {
                    item.put("marksObtained", null);
                    item.put("status", "NOT_SUBMITTED");
                }
                assignList.add(item);
            }
            report.put("assignments", assignList);

            report.put("midExam", buildExamReport(studentId, caId, "MID"));
            report.put("finalExam", buildExamReport(studentId, caId, "FINAL"));

            // CourseResult (overall)
            List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
            Optional<CourseResult> cr = enrollments.stream()
                    .filter(e -> e.getSubjects() != null && e.getSubjects().contains(subject))
                    .findFirst()
                    .flatMap(e -> courseResultRepository
                            .findByStudentIdAndSubjectIdAndEnrollmentId(studentId, subject.getId(), e.getId()));
            report.put("courseResult", cr.orElse(null));

            subjectReports.add(report);
        }

        // Sort subjects by semester number then name
        subjectReports.sort(Comparator.comparingInt(
                (Map<String, Object> r) -> ((Subject) r.get("subject")).getSemesterNumber())
                .thenComparing(r -> ((Subject) r.get("subject")).getSubjectName()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("student", student);
        result.put("subjects", subjectReports);
        return result;
    }

    public Optional<CourseAssignment> resolveCourseAssignment(UUID subjectId) {
        List<CourseAssignment> list = courseAssignmentRepository.findBySubjectId(subjectId);
        return list.stream().filter(CourseAssignment::isActive).findFirst();
    }

    public List<CourseAssignment> getActiveCourseAssignments(UUID subjectId) {
        List<CourseAssignment> list = courseAssignmentRepository.findBySubjectId(subjectId);
        return list.stream().filter(CourseAssignment::isActive).collect(java.util.stream.Collectors.toList());
    }

    public String getLecturerNameForSubject(UUID subjectId) {
        List<CourseAssignment> list = courseAssignmentRepository.findBySubjectId(subjectId);
        return list.stream().filter(CourseAssignment::isActive).findFirst()
                .map(ca -> ca.getLecturer() != null ? ca.getLecturer().getName() : null)
                .orElse(null);
    }

    // --- Lecture Viewer ---
    
    public List<Lecture> getActiveLectures(UUID subjectId) {
        List<CourseAssignment> assignments = courseAssignmentRepository.findBySubjectId(subjectId);
        List<Lecture> allLectures = new ArrayList<>();
        for (CourseAssignment ca : assignments) {
            if (ca.isActive()) {
                allLectures.addAll(
                    lectureRepository.findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(ca.getId())
                );
            }
        }
        allLectures.sort(Comparator.comparingInt(Lecture::getWeekNumber).thenComparingInt(Lecture::getLectureOrder));
        return allLectures;
    }

    // --- Assignment Actions ---
    
    public List<Assignment> getActiveAssignments(UUID subjectId) {
        List<CourseAssignment> assignments = courseAssignmentRepository.findBySubjectId(subjectId);
        List<Assignment> allAssignments = new ArrayList<>();
        for (CourseAssignment ca : assignments) {
            if (ca.isActive()) {
                allAssignments.addAll(assignmentRepository.findByCourseAssignmentId(ca.getId()));
            }
        }
        return allAssignments;
    }
    
    public void submitAssignment(UUID studentId, UUID assignmentId, String fileUrl, String studentComments) {
        String title = assignmentRepository.findById(assignmentId).map(Assignment::getTitle).orElse(assignmentId.toString());
        log.info("Submitting assignment '{}' for student {}", title, studentDisplay(studentId));
        Optional<AssignmentSubmission> existing = assignmentSubmissionRepository.findByStudentIdAndAssignmentId(studentId, assignmentId);
        
        AssignmentSubmission submission;
        if (existing.isPresent()) {
            submission = existing.get();
            submission.setSubmissionUrl(fileUrl);
            submission.setStudentComments(studentComments);
            submission.setSubmittedAt(LocalDateTime.now());
            submission.setStatus("SUBMITTED");
        } else {
            submission = AssignmentSubmission.builder()
                    .studentId(studentId)
                    .assignmentId(assignmentId)
                    .submissionUrl(fileUrl)
                    .studentComments(studentComments)
                    .submittedAt(LocalDateTime.now())
                    .status("SUBMITTED")
                    .build();
        }
        AssignmentSubmission submissionResult = assignmentSubmissionRepository.save(submission);

        try {
            Assignment assignment = assignmentRepository.findById(assignmentId).orElse(null);
            if (assignment != null) {
                CourseAssignment ca = courseAssignmentRepository.findById(assignment.getCourseAssignmentId()).orElse(null);
                if (ca != null && ca.getLecturer() != null) {
                    Student student = studentService.getStudentById(studentId);
                    String studentName = student != null ? student.getName() : "A student";
                    eventPublisher.publishEvent(new NotificationEvent(
                        ca.getLecturer().getUserId(),
                        "Assignment Submitted: " + assignment.getTitle(),
                        studentName + " submitted the assignment \"" + assignment.getTitle() + "\".",
                        NotificationType.LMS,
                        "/lecturer/dashboard",
                        "ASSIGNMENT_SUBMISSION",
                        submissionResult.getId()
                    ));
                }
            }
        } catch (Exception ignored) {
            log.warn("Failed to send assignment submission notification for assignment {} student {}", assignmentId, studentDisplay(studentId), ignored);
        }
    }
    
    public Optional<AssignmentSubmission> getStudentSubmission(UUID studentId, UUID assignmentId) {
        return assignmentSubmissionRepository.findByStudentIdAndAssignmentId(studentId, assignmentId);
    }
    
    // --- Quiz Actions (Auto-Graded) ---
    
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
    
    // --- Online Mid/Final Exams Actions ---
    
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
    
    // --- Exam Creation (Lecturer) ---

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

    @Transactional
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

    // --- Quiz Creation (Lecturer) ---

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

    @Transactional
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

    // --- Student Date Sheet ---

    public List<Map<String, Object>> getStudentDateSheet(UUID studentId) {
        List<Subject> subjects = getStudentActiveCourses(studentId);
        List<UUID> caIds = new ArrayList<>();
        Map<UUID, Subject> caSubjectMap = new HashMap<>();
        Map<UUID, UUID> caSubjectIdMap = new HashMap<>();

        for (Subject subject : subjects) {
            Optional<CourseAssignment> ca = resolveCourseAssignment(subject.getId());
            if (ca.isPresent()) {
                caIds.add(ca.get().getId());
                caSubjectMap.put(ca.get().getId(), subject);
                caSubjectIdMap.put(ca.get().getId(), subject.getId());
            }
        }

        if (caIds.isEmpty()) return Collections.emptyList();

        List<Exam> exams = examRepository.findByCourseAssignmentIdInAndActiveTrueOrderByExamDateAscStartTimeAsc(caIds);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Exam exam : exams) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("exam", exam);
            Subject subject = caSubjectMap.get(exam.getCourseAssignmentId());
            entry.put("subjectName", subject != null ? subject.getSubjectName() : "Unknown");
            entry.put("subjectCode", subject != null ? subject.getSubjectCode() : "N/A");
            entry.put("subjectId", caSubjectIdMap.get(exam.getCourseAssignmentId()));

            ExamAttempt attempt = examAttemptRepository
                    .findByStudentIdAndExamId(studentId, exam.getId()).orElse(null);
            entry.put("attempt", attempt);

            result.add(entry);
        }

        return result;
    }

    // --- Lecture Management ---

    public Lecture createLecture(UUID courseAssignmentId, String title, String description,
                                  String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        log.info("Creating lecture '{}' for courseAssignment {}", title, courseAssignmentId);
        Lecture lecture = Lecture.builder()
                .courseAssignmentId(courseAssignmentId)
                .title(title)
                .description(description)
                .videoUrl(videoUrl)
                .attachmentUrl(attachmentUrl)
                .weekNumber(weekNumber)
                .lectureOrder(lectureOrder)
                .active(true)
                .build();
        return lectureRepository.save(lecture);
    }

    public void deactivateLecture(UUID lectureId) {
        log.info("Deactivating lecture {}", lectureId);
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));
        lecture.setActive(false);
        lectureRepository.save(lecture);
    }

    public Lecture updateLecture(UUID lectureId, String title, String description,
                                  String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        log.info("Updating lecture {}", lectureId);
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));
        lecture.setTitle(title);
        lecture.setDescription(description);
        lecture.setVideoUrl(videoUrl);
        lecture.setAttachmentUrl(attachmentUrl);
        lecture.setWeekNumber(weekNumber);
        lecture.setLectureOrder(lectureOrder);
        return lectureRepository.save(lecture);
    }

    public List<Lecture> getLecturesByCourseAssignment(UUID courseAssignmentId) {
        return lectureRepository.findByCourseAssignmentId(courseAssignmentId);
    }

    // --- Assignment Management ---

    public Assignment createAssignment(UUID courseAssignmentId, String title, String description,
                                        String attachmentUrl, BigDecimal maxMarks, LocalDateTime dueDate) {
        log.info("Creating assignment '{}' for courseAssignment {} maxMarks {}", title, courseAssignmentId, maxMarks);
        Assignment assignment = Assignment.builder()
                .courseAssignmentId(courseAssignmentId)
                .title(title)
                .description(description)
                .attachmentUrl(attachmentUrl)
                .maxMarks(maxMarks)
                .dueDate(dueDate)
                .build();
        return assignmentRepository.save(assignment);
    }

    public List<Assignment> getAssignmentsByCourseAssignment(UUID courseAssignmentId) {
        return assignmentRepository.findByCourseAssignmentId(courseAssignmentId);
    }

    public Optional<Assignment> getAssignmentById(UUID id) {
        return assignmentRepository.findById(id);
    }

    public List<AssignmentSubmission> getSubmissionsForAssignment(UUID assignmentId) {
        return assignmentSubmissionRepository.findByAssignmentId(assignmentId);
    }

    public AssignmentSubmission gradeAssignment(UUID submissionId, BigDecimal score, String feedback, UUID gradedBy) {
        log.info("Grading assignment submission {} score {} by {}", submissionId, score, gradedBy);
        AssignmentSubmission submission = assignmentSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + submissionId));
        submission.setMarksObtained(score);
        submission.setLecturerFeedback(feedback);
        submission.setStatus("GRADED");
        submission.setGradedAt(LocalDateTime.now());
        return assignmentSubmissionRepository.save(submission);
    }

    // --- Exam Grading ---

    public List<ExamAttempt> getSubmissionsForExam(UUID examId) {
        return examAttemptRepository.findByExamId(examId);
    }

    public ExamAttempt gradeExamAttemptQuestion(UUID attemptId, UUID questionId, BigDecimal score, UUID gradedBy) {
        log.info("Grading exam attempt {} question {} score {} by {}", attemptId, questionId, score, gradedBy);
        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new IllegalArgumentException("Exam attempt not found: " + attemptId));
        attempt.setScore(score);
        attempt.setGradedBy(gradedBy);
        attempt.setGradedAt(LocalDateTime.now());
        attempt.setStatus("EVALUATED");
        return examAttemptRepository.save(attempt);
    }

    // --- Promotional Semester Mechanism ---
    
    public boolean evaluateAndPromoteStudent(UUID studentId) {
        log.info("Evaluating and promoting student {}", studentDisplay(studentId));
        Student student = studentService.getStudentById(studentId);
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
        List<Subject> activeSubjects = getStudentActiveCourses(studentId);

        if (activeSubjects.isEmpty()) return false;

        int currentSemester = student.getEntrySemester() != null ? student.getEntrySemester() : 1;
        int newSemester = currentSemester + 1;

        // Get program to check max semesters
        AcademicProgram program = null;
        if (student.getAdmittedProgramId() != null) {
            try {
                program = academicsService.getProgramById(student.getAdmittedProgramId());
            } catch (Exception ignored) {
                log.warn("Failed to load program details", ignored);
            }
        }
        int totalSemesters = (program != null && program.getTotalSemesters() != null)
                ? program.getTotalSemesters() : 8;

        // Don't allow promotion if already at max semester
        if (program != null && currentSemester >= totalSemesters) return false;

        // Find active enrollment for this semester
        UUID activeEnrollmentId = null;
        for (Enrollment enr : enrollments) {
            if (enr.getEntrySemester() == currentSemester && "ACTIVE".equalsIgnoreCase(enr.getStatus().name())) {
                activeEnrollmentId = enr.getId();
                break;
            }
        }
        // If no ACTIVE enrollment, try any with subjects for this semester
        if (activeEnrollmentId == null) {
            for (Enrollment enr : enrollments) {
                if (enr.getSubjects() != null && !enr.getSubjects().isEmpty()) {
                    activeEnrollmentId = enr.getId();
                    break;
                }
            }
        }
        if (activeEnrollmentId == null) return false;

        // Real grade evaluation
        int courseCount = activeSubjects.size();
        boolean allPassed = true;

        for (Subject subject : activeSubjects) {
            CourseResult cr = transcriptService.computeSubjectResult(studentId, subject.getId(), activeEnrollmentId, currentSemester);
            if (cr == null || !"PASSED".equals(cr.getStatus())) {
                allPassed = false;
            }
        }

        if (!allPassed || courseCount == 0) return false;

        // Compute semester GPA & update student cumulative GPA
        transcriptService.computeSemesterGpa(studentId, currentSemester);

        // Update student's current semester
        student.setCurrentSemester(newSemester);
        student.setEntrySemester(newSemester);
        studentService.updateStudent(student.getId(), student);

        // Create a semester Enrollment (status INITIATED) so student can select subjects and pay
        if (program != null && newSemester <= totalSemesters) {
            try {
                // Check if enrollment already exists for this semester
                List<Enrollment> existing = academicsService.getEnrollmentsByStudent(studentId);
                boolean alreadyExists = existing.stream()
                    .anyMatch(e -> e.getSemesterNumber() != null && e.getSemesterNumber() == newSemester);
                if (!alreadyExists) {
                    BigDecimal semesterFee = program.getSemesterFee() != null ? program.getSemesterFee()
                            : program.getProgramFee().divide(BigDecimal.valueOf(totalSemesters), 2, java.math.RoundingMode.HALF_UP);

                    // Find the enrollment for the current semester to copy admission type
                    Enrollment currentEnrollment = null;
                    for (Enrollment enr : existing) {
                        if (enr.getEntrySemester() == currentSemester && "ACTIVE".equalsIgnoreCase(enr.getStatus().name())) {
                            currentEnrollment = enr;
                            break;
                        }
                    }
                    if (currentEnrollment == null && !existing.isEmpty()) {
                        currentEnrollment = existing.get(0);
                    }

                    Enrollment semesterEnrollment = academicsService.createSemesterEnrollment(
                        studentId, student.getAdmittedProgramId(), newSemester, semesterFee,
                        currentEnrollment != null ? currentEnrollment.getAdmissionType() : AdmissionType.REGULAR
                    );

                    eventPublisher.publishEvent(new NotificationEvent(
                        studentId,
                        "Semester " + newSemester + " Registration Open",
                        "You have been promoted to Semester " + newSemester + ". Please select your subjects to continue.",
                        NotificationType.ACADEMIC,
                        "/student/my-enrollments",
                        "SEMESTER_REGISTRATION",
                        semesterEnrollment.getId()
                    ));
                }
            } catch (Exception e) {
                log.warn("Failed to create semester enrollment", e);
            }
        }

        return true;
    }

    public Map<UUID, QuizAttempt> getQuizAttemptMap(UUID studentId, List<Quiz> quizzes) {
        Map<UUID, QuizAttempt> map = new HashMap<>();
        for (Quiz q : quizzes) {
            quizAttemptRepository.findByStudentIdAndQuizId(studentId, q.getId())
                    .ifPresent(attempt -> map.put(q.getId(), attempt));
        }
        return map;
    }

    public Map<UUID, ExamAttempt> getExamAttemptMap(UUID studentId, List<Exam> exams) {
        Map<UUID, ExamAttempt> map = new HashMap<>();
        for (Exam e : exams) {
            examAttemptRepository.findByStudentIdAndExamId(studentId, e.getId())
                    .ifPresent(attempt -> map.put(e.getId(), attempt));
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
}
