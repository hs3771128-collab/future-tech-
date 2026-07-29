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
import com.futuretech.lms.infrastructure.persistence.ExamQuestionRepository;
import com.futuretech.lms.infrastructure.persistence.QuizQuestionRepository;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/lms")
public class LmsStudentRestController {

    private final LmsService lmsService;
    private final TranscriptService transcriptService;
    private final AttendanceService attendanceService;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final UserRepository userRepository;
    private final QuizQuestionRepository quizQuestionRepository;
    private final ExamQuestionRepository examQuestionRepository;

    public LmsStudentRestController(LmsService lmsService,
                                    TranscriptService transcriptService,
                                    AttendanceService attendanceService,
                                    AcademicsService academicsService,
                                    StudentService studentService,
                                    UserRepository userRepository,
                                    QuizQuestionRepository quizQuestionRepository,
                                    ExamQuestionRepository examQuestionRepository) {
        this.lmsService = lmsService;
        this.transcriptService = transcriptService;
        this.attendanceService = attendanceService;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.userRepository = userRepository;
        this.quizQuestionRepository = quizQuestionRepository;
        this.examQuestionRepository = examQuestionRepository;
    }

    private Optional<Student> resolveCurrentStudent(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(auth.getName());
        return userOpt.flatMap(user -> studentService.getStudentByUserId(user.getId()));
    }

    @GetMapping("/courses")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getActiveCourses(Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        List<Subject> courses = lmsService.getStudentActiveCourses(studentOpt.get().getId());
        List<Map<String, Object>> result = courses.stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("subjectCode", s.getSubjectCode());
            m.put("subjectName", s.getSubjectName());
            m.put("creditHours", s.getCreditHours());
            m.put("semesterNumber", s.getSemesterNumber());
            try {
                String lecturerName = lmsService.getLecturerNameForSubject(s.getId());
                m.put("lecturerName", lecturerName);
            } catch (Exception e) {
                m.put("lecturerName", null);
            }
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Active courses retrieved", result));
    }

    @GetMapping("/courses/{subjectId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCourseDetail(
            @PathVariable UUID subjectId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            Subject subject = academicsService.getSubjectById(subjectId);
            List<Lecture> lectures = lmsService.getActiveLectures(subjectId);
            List<Assignment> assignments = lmsService.getActiveAssignments(subjectId);
            List<Quiz> quizzes = lmsService.getActiveQuizzes(subjectId);
            List<Exam> exams = lmsService.getActiveExams(subjectId);

            Map<String, Object> detail = new HashMap<>();
            detail.put("id", subject.getId());
            detail.put("subjectCode", subject.getSubjectCode());
            detail.put("subjectName", subject.getSubjectName());
            detail.put("creditHours", subject.getCreditHours());
            detail.put("semesterNumber", subject.getSemesterNumber());
            detail.put("lecturerName", lmsService.getLecturerNameForSubject(subjectId));

            List<Map<String, Object>> lectureList = lectures.stream().map(l -> {
                Map<String, Object> lm = new HashMap<>();
                lm.put("id", l.getId());
                lm.put("title", l.getTitle());
                lm.put("description", l.getDescription());
                lm.put("videoUrl", l.getVideoUrl());
                lm.put("attachmentUrl", l.getAttachmentUrl());
                lm.put("weekNumber", l.getWeekNumber());
                lm.put("lectureOrder", l.getLectureOrder());
                return lm;
            }).collect(Collectors.toList());
            detail.put("lectures", lectureList);

            List<Map<String, Object>> assignmentList = assignments.stream().map(a -> {
                Map<String, Object> am = new HashMap<>();
                am.put("id", a.getId());
                am.put("title", a.getTitle());
                am.put("description", a.getDescription());
                am.put("maxMarks", a.getMaxMarks());
                am.put("dueDate", a.getDueDate());
                return am;
            }).collect(Collectors.toList());
            detail.put("assignments", assignmentList);

            List<Map<String, Object>> quizList = quizzes.stream().map(q -> {
                Map<String, Object> qm = new HashMap<>();
                qm.put("id", q.getId());
                qm.put("title", q.getTitle());
                qm.put("description", q.getDescription());
                qm.put("timeLimitMinutes", q.getTimeLimitMinutes());
                qm.put("maxMarks", q.getMaxMarks());
                qm.put("active", q.isActive());
                return qm;
            }).collect(Collectors.toList());
            detail.put("quizzes", quizList);

            List<Map<String, Object>> examList = exams.stream().map(e -> {
                Map<String, Object> em = new HashMap<>();
                em.put("id", e.getId());
                em.put("examType", e.getExamType());
                em.put("title", e.getTitle());
                em.put("description", e.getDescription());
                em.put("timeLimitMinutes", e.getTimeLimitMinutes());
                em.put("maxMarks", e.getMaxMarks());
                em.put("examDate", e.getExamDate());
                em.put("startTime", e.getStartTime());
                em.put("location", e.getLocation());
                em.put("active", e.isActive());
                return em;
            }).collect(Collectors.toList());
            detail.put("exams", examList);

            return ResponseEntity.ok(ApiResponse.success("Course detail retrieved", detail));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Course not found: " + e.getMessage()));
        }
    }

    @GetMapping("/courses/{subjectId}/lectures")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCourseLectures(
            @PathVariable UUID subjectId) {
        List<Lecture> lectures = lmsService.getActiveLectures(subjectId);
        List<Map<String, Object>> result = lectures.stream().map(l -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", l.getId());
            m.put("title", l.getTitle());
            m.put("description", l.getDescription());
            m.put("videoUrl", l.getVideoUrl());
            m.put("attachmentUrl", l.getAttachmentUrl());
            m.put("weekNumber", l.getWeekNumber());
            m.put("lectureOrder", l.getLectureOrder());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Lectures retrieved", result));
    }

    @GetMapping("/quizzes/{quizId}/start")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startQuiz(
            @PathVariable UUID quizId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        Map<String, Object> result = new HashMap<>();
        try {
            QuizAttempt attempt = lmsService.startQuiz(studentOpt.get().getId(), quizId);
            result.put("attemptId", attempt.getId());
            result.put("status", attempt.getStatus());
            result.put("startedAt", attempt.getStartedAt());

            if ("COMPLETED".equals(attempt.getStatus())) {
                result.put("score", attempt.getScore());
                result.put("completed", true);
                result.put("quizBreakdown", lmsService.getQuizBreakdown(attempt.getId()));
            } else {
                List<QuizQuestion> questions = quizQuestionRepository.findByQuizId(quizId);
                List<Map<String, Object>> questionList = questions.stream().map(q -> {
                    Map<String, Object> qm = new HashMap<>();
                    qm.put("id", q.getId());
                    qm.put("questionText", q.getQuestionText());
                    qm.put("optionA", q.getOptionA());
                    qm.put("optionB", q.getOptionB());
                    qm.put("optionC", q.getOptionC());
                    qm.put("optionD", q.getOptionD());
                    qm.put("marks", q.getMarks());
                    return qm;
                }).collect(Collectors.toList());
                result.put("questions", questionList);
                result.put("completed", false);
            }
            return ResponseEntity.ok(ApiResponse.success("Quiz started", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to start quiz: " + e.getMessage()));
        }
    }

    @PostMapping("/quizzes/{quizId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitQuiz(
            @PathVariable UUID quizId,
            @RequestBody Map<String, String> answers,
            Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            Map<UUID, String> parsedAnswers = new HashMap<>();
            for (Map.Entry<String, String> entry : answers.entrySet()) {
                parsedAnswers.put(UUID.fromString(entry.getKey()), entry.getValue());
            }
            lmsService.submitQuizAnswers(studentOpt.get().getId(), quizId, parsedAnswers);
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Quiz submitted successfully");

            Optional<QuizAttempt> attemptOpt = lmsService.getQuizAttemptMap(studentOpt.get().getId(),
                    List.of()).values().stream()
                    .filter(a -> a.getQuizId().equals(quizId))
                    .findFirst();
            attemptOpt.ifPresent(a -> {
                result.put("attemptId", a.getId());
                result.put("score", a.getScore());
                result.put("quizBreakdown", lmsService.getQuizBreakdown(a.getId()));
            });
            return ResponseEntity.ok(ApiResponse.success("Quiz submitted", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to submit quiz: " + e.getMessage()));
        }
    }

    @GetMapping("/quizzes/{quizId}/result")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getQuizResult(
            @PathVariable UUID quizId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            QuizAttempt attempt = lmsService.getQuizAttemptMap(studentOpt.get().getId(),
                    List.of()).values().stream()
                    .filter(a -> a.getQuizId().equals(quizId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No attempt found"));
            Map<String, Object> result = new HashMap<>();
            result.put("attemptId", attempt.getId());
            result.put("score", attempt.getScore());
            result.put("status", attempt.getStatus());
            result.put("startedAt", attempt.getStartedAt());
            result.put("submittedAt", attempt.getSubmittedAt());
            result.put("quizBreakdown", lmsService.getQuizBreakdown(attempt.getId()));
            return ResponseEntity.ok(ApiResponse.success("Quiz result retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to get quiz result: " + e.getMessage()));
        }
    }

    @GetMapping("/exams/{examId}/start")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startExam(
            @PathVariable UUID examId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        Map<String, Object> result = new HashMap<>();
        try {
            ExamAttempt attempt = lmsService.startExam(studentOpt.get().getId(), examId);
            result.put("attemptId", attempt.getId());
            result.put("status", attempt.getStatus());
            result.put("startedAt", attempt.getStartedAt());

            if (!"STARTED".equals(attempt.getStatus())) {
                result.put("score", attempt.getScore());
                result.put("completed", true);
                if ("EVALUATED".equals(attempt.getStatus())) {
                    result.put("examBreakdown", lmsService.getExamBreakdown(attempt.getId()));
                }
            } else {
                List<ExamQuestion> questions = examQuestionRepository.findByExamId(examId);
                List<Map<String, Object>> questionList = questions.stream().map(q -> {
                    Map<String, Object> qm = new HashMap<>();
                    qm.put("id", q.getId());
                    qm.put("questionText", q.getQuestionText());
                    qm.put("questionType", q.getQuestionType());
                    qm.put("optionA", q.getOptionA());
                    qm.put("optionB", q.getOptionB());
                    qm.put("optionC", q.getOptionC());
                    qm.put("optionD", q.getOptionD());
                    qm.put("marks", q.getMarks());
                    return qm;
                }).collect(Collectors.toList());
                result.put("questions", questionList);
                result.put("completed", false);
            }
            return ResponseEntity.ok(ApiResponse.success("Exam started", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to start exam: " + e.getMessage()));
        }
    }

    @PostMapping("/exams/{examId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitExam(
            @PathVariable UUID examId,
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, String> mcqAnswers = (Map<String, String>) body.getOrDefault("mcqAnswers", new HashMap<>());
            @SuppressWarnings("unchecked")
            Map<String, String> descAnswers = (Map<String, String>) body.getOrDefault("descAnswers", new HashMap<>());

            Map<UUID, String> parsedMcq = new HashMap<>();
            Map<UUID, String> parsedDesc = new HashMap<>();
            for (Map.Entry<String, String> e : mcqAnswers.entrySet()) {
                parsedMcq.put(UUID.fromString(e.getKey()), e.getValue());
            }
            for (Map.Entry<String, String> e : descAnswers.entrySet()) {
                parsedDesc.put(UUID.fromString(e.getKey()), e.getValue());
            }

            lmsService.submitExamAnswers(studentOpt.get().getId(), examId, parsedMcq, parsedDesc);
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Exam submitted successfully");
            return ResponseEntity.ok(ApiResponse.success("Exam submitted", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to submit exam: " + e.getMessage()));
        }
    }

    @GetMapping("/exams/{examId}/result")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getExamResult(
            @PathVariable UUID examId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            List<Exam> singleExamList = List.of(lmsService.getExamById(examId));
            Map<UUID, ExamAttempt> attemptMap = lmsService.getExamAttemptMap(
                    studentOpt.get().getId(), singleExamList);
            ExamAttempt attempt = attemptMap.get(examId);
            if (attempt == null) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("No attempt found for this exam"));
            }
            Map<String, Object> result = new HashMap<>();
            result.put("attemptId", attempt.getId());
            result.put("score", attempt.getScore());
            result.put("status", attempt.getStatus());
            result.put("startedAt", attempt.getStartedAt());
            result.put("submittedAt", attempt.getSubmittedAt());
            if ("EVALUATED".equals(attempt.getStatus())) {
                result.put("examBreakdown", lmsService.getExamBreakdown(attempt.getId()));
            }
            return ResponseEntity.ok(ApiResponse.success("Exam result retrieved", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to get exam result: " + e.getMessage()));
        }
    }

    @GetMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAssignment(
            @PathVariable UUID assignmentId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        Map<String, Object> result = new HashMap<>();
        Assignment assignment = null;
        for (Subject s : lmsService.getStudentActiveCourses(studentOpt.get().getId())) {
            List<Assignment> assignments = lmsService.getActiveAssignments(s.getId());
            assignment = assignments.stream()
                    .filter(a -> a.getId().equals(assignmentId))
                    .findFirst().orElse(null);
            if (assignment != null) break;
        }
        if (assignment == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Assignment not found"));
        }
        result.put("id", assignment.getId());
        result.put("courseAssignmentId", assignment.getCourseAssignmentId());
        result.put("title", assignment.getTitle());
        result.put("description", assignment.getDescription());
        result.put("maxMarks", assignment.getMaxMarks());
        result.put("dueDate", assignment.getDueDate());
        result.put("attachmentUrl", assignment.getAttachmentUrl());

        Optional<AssignmentSubmission> submission = lmsService.getStudentSubmission(
                studentOpt.get().getId(), assignmentId);
        submission.ifPresent(s -> {
            Map<String, Object> subMap = new HashMap<>();
            subMap.put("id", s.getId());
            subMap.put("submissionUrl", s.getSubmissionUrl());
            subMap.put("studentComments", s.getStudentComments());
            subMap.put("status", s.getStatus());
            subMap.put("marksObtained", s.getMarksObtained());
            subMap.put("lecturerFeedback", s.getLecturerFeedback());
            subMap.put("submittedAt", s.getSubmittedAt());
            result.put("submission", subMap);
        });
        return ResponseEntity.ok(ApiResponse.success("Assignment retrieved", result));
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> submitAssignment(
            @PathVariable UUID assignmentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String studentComments,
            Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("No file selected"));
            }
            String originalName = file.getOriginalFilename();
            if (originalName == null || originalName.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Invalid file name"));
            }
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
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Assignment submitted successfully");
            result.put("fileUrl", submissionUrl);
            return ResponseEntity.ok(ApiResponse.success("Assignment submitted", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to submit assignment: " + e.getMessage()));
        }
    }

    @GetMapping("/transcript")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTranscript(Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            Map<String, Object> transcript = transcriptService.getTranscript(studentOpt.get().getId());
            return ResponseEntity.ok(ApiResponse.success("Transcript retrieved", transcript));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to load transcript: " + e.getMessage()));
        }
    }

    @GetMapping("/performance")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPerformanceReport(Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            Map<String, Object> report = lmsService.getStudentPerformanceReport(studentOpt.get().getId());
            return ResponseEntity.ok(ApiResponse.success("Performance report retrieved", report));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to load performance report: " + e.getMessage()));
        }
    }

    @GetMapping("/attendance/{subjectId}")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAttendanceSummary(
            @PathVariable UUID subjectId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            List<CourseAssignment> cas = lmsService.getActiveCourseAssignments(subjectId);
            if (cas.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.success("No course assignment found", new HashMap<>()));
            }
            Map<String, Object> summary = attendanceService.getStudentAttendanceSummary(
                    studentOpt.get().getId(), cas.get(0).getId());
            return ResponseEntity.ok(ApiResponse.success("Attendance summary retrieved", summary));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to load attendance: " + e.getMessage()));
        }
    }

    @GetMapping("/attendance/{lectureId}/status")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAttendanceStatus(
            @PathVariable UUID lectureId, Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        Map<String, Object> result = new HashMap<>();
        Attendance att = attendanceService.getAttendanceForLecture(lectureId).stream()
                .filter(a -> a.getStudentId().equals(studentOpt.get().getId()))
                .findFirst().orElse(null);
        result.put("recorded", att != null);
        result.put("status", att != null ? att.getStatus() : null);
        return ResponseEntity.ok(ApiResponse.success("Attendance status retrieved", result));
    }

    @GetMapping("/date-sheet")
    @PreAuthorize("hasAuthority('profile:read')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getDateSheet(Authentication auth) {
        Optional<Student> studentOpt = resolveCurrentStudent(auth);
        if (studentOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Student profile not found"));
        }
        try {
            List<Map<String, Object>> dateSheet = lmsService.getStudentDateSheet(studentOpt.get().getId());
            return ResponseEntity.ok(ApiResponse.success("Date sheet retrieved", dateSheet));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Failed to load date sheet: " + e.getMessage()));
        }
    }
}
