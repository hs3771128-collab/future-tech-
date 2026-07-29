package com.futuretech.lms.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Subject;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lms.application.AttendanceService;
import com.futuretech.lms.application.LmsService;
import com.futuretech.lms.application.TranscriptService;
import com.futuretech.lms.domain.*;
import com.futuretech.lms.infrastructure.persistence.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Controller
@RequestMapping("/student/lms")
public class LmsViewController {

    private final LmsService lmsService;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final TranscriptService transcriptService;
    private static final Logger logger = LoggerFactory.getLogger(LmsViewController.class);

    public LmsViewController(LmsService lmsService,
                             AcademicsService academicsService,
                             StudentService studentService,
                             AttendanceService attendanceService,
                             AttendanceRepository attendanceRepository,
                             UserRepository userRepository,
                             QuizQuestionRepository quizQuestionRepository,
                             ExamQuestionRepository examQuestionRepository,
                             TranscriptService transcriptService) {
        this.lmsService = lmsService;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.transcriptService = transcriptService;
    }

    private Optional<Student> resolveCurrentStudent(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(authentication.getName());
        return userOpt.flatMap(user -> studentService.getStudentByUserId(user.getId()));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('profile:read')")
    public String lmsDashboard(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/profile?new=true";
        }

        Student student = studentOpt.get();
        List<Subject> activeCourses = lmsService.getStudentActiveCourses(student.getId());

        int currentSem = student.getEntrySemester() != null ? student.getEntrySemester() : 1;
        boolean feeBlocked = lmsService.hasUnpaidSemesterFee(student.getId(), currentSem);

        model.addAttribute("student", student);
        model.addAttribute("courses", activeCourses);
        model.addAttribute("feeBlocked", feeBlocked);
        return "student/lms/dashboard";
    }

    @GetMapping("/course/{subjectId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public String viewCourse(Model model, @PathVariable UUID subjectId, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/student/profile?new=true";

        try {
            Subject subject = academicsService.getSubjectById(subjectId);
            List<Lecture> lectures = lmsService.getActiveLectures(subjectId);
            List<Assignment> assignments = lmsService.getActiveAssignments(subjectId);
            List<Quiz> quizzes = lmsService.getActiveQuizzes(subjectId);
            List<Exam> exams = lmsService.getActiveExams(subjectId);

            Student student = studentOpt.get();
            model.addAttribute("student", student);
            model.addAttribute("subject", subject);
            model.addAttribute("lectures", lectures);
            model.addAttribute("assignments", assignments);
            model.addAttribute("quizzes", quizzes);
            model.addAttribute("exams", exams);

            Map<String, String> attStatusMap = new HashMap<>();
            for (Lecture lec : lectures) {
                attStatusMap.put(lec.getId().toString(), "UNMARKED");
            }
            String lecturerName = lmsService.getLecturerNameForSubject(subjectId);
            model.addAttribute("lecturerName", lecturerName);

            try {
                List<CourseAssignment> cas = lmsService.getActiveCourseAssignments(subjectId);
                if (!cas.isEmpty()) {
                    CourseAssignment ca = cas.get(0);
                    Map<String, Object> summary = attendanceService.getStudentAttendanceSummary(student.getId(), ca.getId());
                    model.addAttribute("attendanceSummary", summary);
                }
            } catch (Exception e) {
                logger.warn("Failed to load attendance summary for subject {}: {}", subjectId, e.getMessage());
            }

            for (Lecture lec : lectures) {
                try {
                    Attendance rec = attendanceRepository.findByLectureIdAndStudentId(lec.getId(), student.getId()).orElse(null);
                    String status = rec != null ? rec.getStatus() : "UNMARKED";
                    attStatusMap.put(lec.getId().toString(), status);
                } catch (Exception e) {
                    logger.warn("Failed to lookup attendance for lecture {} student {}: {}", lec.getId(), student.getId(), e.getMessage());
                }
            }
            model.addAttribute("attendanceStatusMap", attStatusMap);

            Map<UUID, QuizAttempt> quizAttempts = lmsService.getQuizAttemptMap(student.getId(), quizzes);
            Map<UUID, ExamAttempt> examAttempts = lmsService.getExamAttemptMap(student.getId(), exams);
            model.addAttribute("quizAttempts", quizAttempts);
            model.addAttribute("examAttempts", examAttempts);

            return "student/lms/course-view";
        } catch (Exception e) {
            logger.error("Failed to load course {} for student {}: {}", subjectId, studentOpt.get().getId(), e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/course/{subjectId}/lecture/{lectureId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public String watchLecture(Model model, @PathVariable UUID subjectId, @PathVariable UUID lectureId, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Subject subject = academicsService.getSubjectById(subjectId);
        List<Lecture> lectures = lmsService.getActiveLectures(subjectId);
        Lecture lecture = lectures.stream()
                .filter(l -> l.getId().equals(lectureId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found"));

        model.addAttribute("student", studentOpt.get());
        model.addAttribute("subject", subject);
        model.addAttribute("lecture", lecture);
        return "student/lms/lecture-viewer";
    }

    @GetMapping("/course/{subjectId}/quiz/{quizId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public String attemptQuiz(Model model, @PathVariable UUID subjectId, @PathVariable UUID quizId, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Subject subject = academicsService.getSubjectById(subjectId);
        QuizAttempt attempt = lmsService.startQuiz(studentOpt.get().getId(), quizId);
        
        if ("COMPLETED".equals(attempt.getStatus())) {
            model.addAttribute("score", attempt.getScore());
            model.addAttribute("completed", true);
            model.addAttribute("quizBreakdown", lmsService.getQuizBreakdown(attempt.getId()));
        } else {
            List<QuizQuestion> questions = quizQuestionRepository.findByQuizId(quizId);
            model.addAttribute("questions", questions);
            model.addAttribute("completed", false);
        }

        model.addAttribute("student", studentOpt.get());
        model.addAttribute("subject", subject);
        model.addAttribute("quizId", quizId);
        return "student/lms/quiz-taker";
    }

    @PostMapping("/course/{subjectId}/quiz/{quizId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public String submitQuiz(@PathVariable UUID subjectId,
                             @PathVariable UUID quizId,
                             @RequestParam Map<String, String> params,
                             RedirectAttributes redirectAttributes,
                             Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Map<UUID, String> answers = new HashMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey().startsWith("question_")) {
                UUID qId = UUID.fromString(entry.getKey().replace("question_", ""));
                answers.put(qId, entry.getValue());
            }
        }

        try {
            lmsService.submitQuizAnswers(studentOpt.get().getId(), quizId, answers);
            redirectAttributes.addFlashAttribute("successMessage", "Quiz completed successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/student/lms/course/" + subjectId + "/quiz/" + quizId;
    }

    @GetMapping("/course/{subjectId}/assignment/{assignmentId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public String viewAssignment(Model model, @PathVariable UUID subjectId, @PathVariable UUID assignmentId, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Subject subject = academicsService.getSubjectById(subjectId);
        List<Assignment> list = lmsService.getActiveAssignments(subjectId);
        Assignment assignment = list.stream()
                .filter(a -> a.getId().equals(assignmentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));

        Optional<AssignmentSubmission> submissionOpt = lmsService.getStudentSubmission(studentOpt.get().getId(), assignmentId);

        model.addAttribute("student", studentOpt.get());
        model.addAttribute("subject", subject);
        model.addAttribute("assignment", assignment);
        model.addAttribute("submission", submissionOpt.orElse(null));
        return "student/lms/assignment-view";
    }

    @PostMapping("/course/{subjectId}/assignment/{assignmentId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public String submitAssignment(@PathVariable UUID subjectId,
                                   @PathVariable UUID assignmentId,
                                   @RequestParam("file") MultipartFile file,
                                   @RequestParam String studentComments,
                                   RedirectAttributes redirectAttributes,
                                   Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        try {
            if (file.isEmpty()) throw new IllegalArgumentException("No file selected.");

            String originalName = file.getOriginalFilename();
            if (originalName == null || originalName.isBlank()) throw new IllegalArgumentException("Invalid file name.");

            String ext = "";
            int dot = originalName.lastIndexOf('.');
            if (dot > 0) ext = originalName.substring(dot);

            String fileName = UUID.randomUUID().toString().substring(0, 8) + "_" + assignmentId + ext;
            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "assignments");
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(fileName);
            Files.copy(file.getInputStream(), target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            String submissionUrl = "/uploads/assignments/" + fileName;
            lmsService.submitAssignment(studentOpt.get().getId(), assignmentId, submissionUrl, studentComments);
            redirectAttributes.addFlashAttribute("successMessage", "Assignment uploaded successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/student/lms/course/" + subjectId + "/assignment/" + assignmentId;
    }

    @GetMapping("/course/{subjectId}/exam/{examId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public String attemptExam(Model model, @PathVariable UUID subjectId, @PathVariable UUID examId, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Subject subject = academicsService.getSubjectById(subjectId);
        ExamAttempt attempt = lmsService.startExam(studentOpt.get().getId(), examId);

        if (!"STARTED".equals(attempt.getStatus())) {
            model.addAttribute("score", attempt.getScore());
            model.addAttribute("completed", true);
            model.addAttribute("status", attempt.getStatus());
            if ("EVALUATED".equals(attempt.getStatus())) {
                model.addAttribute("examBreakdown", lmsService.getExamBreakdown(attempt.getId()));
            }
        } else {
            List<ExamQuestion> questions = examQuestionRepository.findByExamId(examId);
            model.addAttribute("questions", questions);
            model.addAttribute("completed", false);
        }

        model.addAttribute("student", studentOpt.get());
        model.addAttribute("subject", subject);
        model.addAttribute("examId", examId);
        return "student/lms/exam-taker";
    }

    @PostMapping("/course/{subjectId}/exam/{examId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public String submitExam(@PathVariable UUID subjectId,
                             @PathVariable UUID examId,
                             @RequestParam Map<String, String> params,
                             RedirectAttributes redirectAttributes,
                             Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/login";

        Map<UUID, String> mcqAnswers = new HashMap<>();
        Map<UUID, String> descAnswers = new HashMap<>();

        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey().startsWith("mcq_")) {
                UUID qId = UUID.fromString(entry.getKey().replace("mcq_", ""));
                mcqAnswers.put(qId, entry.getValue());
            } else if (entry.getKey().startsWith("desc_")) {
                UUID qId = UUID.fromString(entry.getKey().replace("desc_", ""));
                descAnswers.put(qId, entry.getValue());
            }
        }

        try {
            lmsService.submitExamAnswers(studentOpt.get().getId(), examId, mcqAnswers, descAnswers);
            redirectAttributes.addFlashAttribute("successMessage", "Exam submitted successfully! Descriptive answers are pending lecturer grading.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/student/lms/course/" + subjectId + "/exam/" + examId;
    }

    @GetMapping("/date-sheet")
    @PreAuthorize("hasAuthority('profile:read')")
    public String dateSheet(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/student/profile?new=true";

        List<Map<String, Object>> exams = lmsService.getStudentDateSheet(studentOpt.get().getId());

        model.addAttribute("student", studentOpt.get());
        model.addAttribute("exams", exams);
        return "student/lms/date-sheet";
    }

    @GetMapping("/transcript")
    @PreAuthorize("hasAuthority('profile:read')")
    public String viewTranscript(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/student/profile?new=true";
        Student student = studentOpt.get();

        try {
            Map<String, Object> transcript = transcriptService.getTranscript(student.getId());
            model.addAttribute("transcript", transcript);
            model.addAttribute("student", student);

            Map<Integer, List<Map<String, Object>>> semSubjects =
                    (Map<Integer, List<Map<String, Object>>>) transcript.get("semesterSubjects");
            model.addAttribute("semesterSubjects", semSubjects);
            model.addAttribute("cumulativeGpa", transcript.get("cumulativeGpa") != null ? transcript.get("cumulativeGpa") : BigDecimal.ZERO);
            model.addAttribute("totalCreditsEarned", transcript.get("totalCreditsEarned"));
            model.addAttribute("totalCreditsAttempted", transcript.get("totalCreditsAttempted"));

            Map<Integer, com.futuretech.lms.domain.SemesterGpa> sgMap =
                    (Map<Integer, com.futuretech.lms.domain.SemesterGpa>) transcript.get("semesterGpas");
            model.addAttribute("semesterGpas", sgMap);

            // Official transcript metadata
            model.addAttribute("issueDate", LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
            model.addAttribute("controlNumber", "TXN-" + student.getRollNumber() + "-" + LocalDate.now().getYear() + "-" + String.format("%04d", (int)(Math.random() * 9999)));
            model.addAttribute("registrarName", "Prof. Dr. Sarah Ahmed");
        } catch (Exception e) {
            logger.error("Failed to load transcript for student {}: {}", student.getId(), e.getMessage(), e);
            model.addAttribute("errorMessage", "Failed to load transcript: " + e.getMessage());
            model.addAttribute("semesterSubjects", new LinkedHashMap<>());
            model.addAttribute("semesterGpas", new LinkedHashMap<>());
            model.addAttribute("cumulativeGpa", BigDecimal.ZERO);
            model.addAttribute("totalCreditsEarned", 0);
            model.addAttribute("totalCreditsAttempted", 0);
        }

        model.addAttribute("student", student);
        return "student/lms/transcript";

        // Page title for breadcrumb
        // controller should set breadcrumb if needed
    }

    @GetMapping("/performance")
    @PreAuthorize("hasAuthority('profile:read')")
    public String performanceReport(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) return "redirect:/student/profile?new=true";

        try {
            Map<String, Object> report = lmsService.getStudentPerformanceReport(studentOpt.get().getId());
            model.addAttribute("report", report);
            model.addAttribute("student", report.get("student"));
            model.addAttribute("subjects", report.get("subjects"));
        } catch (Exception e) {
            logger.error("Failed to load performance report: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Failed to load performance report: " + e.getMessage());
            model.addAttribute("subjects", List.of());
        }
        return "student/lms/performance-report";
    }
}
