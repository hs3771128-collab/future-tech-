package com.futuretech.lecturer.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Subject;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lecturer.application.LecturerService;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.domain.Lecturer;
import com.futuretech.lms.application.AttendanceService;
import com.futuretech.lms.application.LmsService;
import com.futuretech.lms.application.TranscriptService;
import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.AssignmentSubmission;
import com.futuretech.lms.domain.Attendance;
import com.futuretech.lms.domain.Exam;
import com.futuretech.lms.domain.ExamAnswer;
import com.futuretech.lms.domain.ExamAttempt;
import com.futuretech.lms.domain.ExamQuestion;
import com.futuretech.lms.domain.Lecture;
import com.futuretech.lms.domain.Quiz;
import com.futuretech.lms.domain.QuizQuestion;
import com.futuretech.lms.infrastructure.persistence.ExamAnswerRepository;
import com.futuretech.lms.infrastructure.persistence.ExamQuestionRepository;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/lecturer")
public class LecturerViewController {

    private static final Logger logger = LoggerFactory.getLogger(LecturerViewController.class);

    private final LecturerService lecturerService;
    private final LmsService lmsService;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final UserRepository userRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamAnswerRepository examAnswerRepository;
    private final TranscriptService transcriptService;

    public LecturerViewController(LecturerService lecturerService,
                                  LmsService lmsService,
                                  AcademicsService academicsService,
                                  StudentService studentService,
                                  AttendanceService attendanceService,
                                  UserRepository userRepository,
                                  ExamQuestionRepository examQuestionRepository,
                                  ExamAnswerRepository examAnswerRepository,
                                  TranscriptService transcriptService) {
        this.lecturerService = lecturerService;
        this.lmsService = lmsService;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.userRepository = userRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examAnswerRepository = examAnswerRepository;
        this.transcriptService = transcriptService;
    }

    private Optional<Lecturer> resolveCurrentLecturer(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(authentication.getName());
        return userOpt.flatMap(user -> lecturerService.getLecturerByUserId(user.getId()));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String lecturerDashboard(Model model, Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) {
            return "redirect:/login?error=unauthorized";
        }

        Lecturer lecturer = lecturerOpt.get();
        List<CourseAssignment> courseAssignments = lecturerService.getAssignedCoursesByLecturer(lecturer.getId());
        
        List<Map<String, Object>> assignedCoursesDetails = new ArrayList<>();
        for (CourseAssignment ca : courseAssignments) {
            try {
                Subject subject = academicsService.getSubjectById(ca.getSubjectId());
                Map<String, Object> details = new HashMap<>();
                details.put("id", ca.getId());
                details.put("subjectId", ca.getSubjectId());
                details.put("subjectName", subject.getSubjectName());
                details.put("subjectCode", subject.getSubjectCode());
                details.put("semesterCode", ca.getSemesterCode());
                details.put("lectureCount", lecturerService.getLecturesByCourse(ca.getId()).size());
                details.put("assignmentCount", lecturerService.getAssignmentsByCourse(ca.getId()).size());
                assignedCoursesDetails.add(details);
            } catch (Exception e) {
                logger.warn("Skipping course assignment {}: subject_id={} not found in subjects table", ca.getId(), ca.getSubjectId());
            }
        }

        model.addAttribute("lecturer", lecturer);
        model.addAttribute("courses", assignedCoursesDetails);
        return "lecturer/dashboard";
    }

    @GetMapping("/grades")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String lecturerGrades(Model model, Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) {
            return "redirect:/login?error=unauthorized";
        }

        Lecturer lecturer = lecturerOpt.get();
        List<CourseAssignment> courseAssignments = lecturerService.getAssignedCoursesByLecturer(lecturer.getId());

        List<Map<String, Object>> gradeCourses = new ArrayList<>();
        for (CourseAssignment ca : courseAssignments) {
            try {
                Subject subject = academicsService.getSubjectById(ca.getSubjectId());
                Map<String, Object> details = new HashMap<>();
                details.put("id", ca.getId());
                details.put("subjectName", subject.getSubjectName());
                details.put("subjectCode", subject.getSubjectCode());
                details.put("semesterCode", ca.getSemesterCode());

                List<Assignment> assignments = lecturerService.getAssignmentsByCourse(ca.getId());
                details.put("assignmentCount", assignments.size());

                int pendingSubmissions = 0;
                for (Assignment a : assignments) {
                    List<AssignmentSubmission> subs = lecturerService.getSubmissionsForAssignment(a.getId());
                    for (AssignmentSubmission s : subs) {
                        if (!"GRADED".equals(s.getStatus())) pendingSubmissions++;
                    }
                }
                details.put("pendingSubmissions", pendingSubmissions);

                List<Exam> exams = lmsService.getExamsByCourseAssignment(ca.getId());
                details.put("examCount", exams.size());

                int pendingExams = 0;
                for (Exam e : exams) {
                    List<ExamAttempt> attempts = lecturerService.getSubmissionsForExam(e.getId());
                    for (ExamAttempt att : attempts) {
                        if (!"EVALUATED".equals(att.getStatus())) pendingExams++;
                    }
                }
                details.put("pendingExams", pendingExams);

                gradeCourses.add(details);
            } catch (Exception e) {
                logger.warn("Skipping course {} for grades page", ca.getId());
            }
        }

        model.addAttribute("lecturer", lecturer);
        model.addAttribute("courses", gradeCourses);
        return "lecturer/grades";
    }

    @GetMapping("/course/{caId}")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String viewCourse(Model model, @PathVariable UUID caId, Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        List<Lecture> lectures = lecturerService.getLecturesByCourse(caId);
        List<Assignment> assignments = lecturerService.getAssignmentsByCourse(caId);
        List<Exam> exams = lmsService.getExamsByCourseAssignment(caId);
        List<Quiz> quizzes = lmsService.getQuizzesByCourseAssignment(caId);

        model.addAttribute("lecturer", lecturerOpt.get());
        model.addAttribute("courseAssignmentId", caId);
        model.addAttribute("lectures", lectures);
        model.addAttribute("assignments", assignments);
        model.addAttribute("exams", exams);
        model.addAttribute("quizzes", quizzes);
        try {
            model.addAttribute("attendanceGrid", attendanceService.getLecturerAttendanceGrid(caId));
        } catch (Exception ignored) {
            Map<String, Object> emptyGrid = new HashMap<>();
            emptyGrid.put("lectures", Collections.emptyList());
            emptyGrid.put("students", Collections.emptyList());
            emptyGrid.put("lectureCount", 0);
            emptyGrid.put("studentCount", 0);
            model.addAttribute("attendanceGrid", emptyGrid);
        }
        return "lecturer/course-view";
    }

    @PostMapping("/attendance/mark")
    @PreAuthorize("hasAuthority('lecturer:write')")
    @ResponseBody
    public Map<String, Object> markAttendance(@RequestParam UUID lectureId,
                                               @RequestParam UUID studentId,
                                               @RequestParam String status,
                                               Authentication authentication) {
        Map<String, Object> result = new HashMap<>();
        try {
            Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
            if (lecturerOpt.isEmpty()) {
                result.put("success", false);
                result.put("message", "Unauthorized");
                return result;
            }
            attendanceService.markAttendance(lectureId, studentId, lecturerOpt.get().getId(), status, null);
            result.put("success", true);
            result.put("message", "Attendance marked");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/course/{caId}/lecture")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String addLecture(@PathVariable UUID caId,
                             @RequestParam String title,
                             @RequestParam String description,
                             @RequestParam String videoUrl,
                             @RequestParam String attachmentUrl,
                             @RequestParam int weekNumber,
                             @RequestParam int lectureOrder,
                             RedirectAttributes redirectAttributes,
                             Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        try {
            lecturerService.addLecture(caId, title, description, videoUrl, attachmentUrl, weekNumber, lectureOrder);
            redirectAttributes.addFlashAttribute("successMessage", "Lecture published successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + caId;
    }

    @PostMapping("/lecture/{lectureId}/update")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String updateLecture(@PathVariable UUID lectureId,
                                @RequestParam UUID courseAssignmentId,
                                @RequestParam String title,
                                @RequestParam String description,
                                @RequestParam String videoUrl,
                                @RequestParam String attachmentUrl,
                                @RequestParam int weekNumber,
                                @RequestParam int lectureOrder,
                                RedirectAttributes redirectAttributes,
                                Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lecturerService.updateLecture(lectureId, title, description, videoUrl, attachmentUrl, weekNumber, lectureOrder);
            redirectAttributes.addFlashAttribute("successMessage", "Lecture updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/lecture/{lectureId}/delete")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String deleteLecture(@PathVariable UUID lectureId,
                                @RequestParam UUID courseAssignmentId,
                                RedirectAttributes redirectAttributes,
                                Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lecturerService.deleteLecture(lectureId);
            redirectAttributes.addFlashAttribute("successMessage", "Lecture deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/course/{caId}/assignment")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String addAssignment(@PathVariable UUID caId,
                                @RequestParam String title,
                                @RequestParam String description,
                                @RequestParam String attachmentUrl,
                                @RequestParam BigDecimal maxMarks,
                                @RequestParam String dueDateStr,
                                RedirectAttributes redirectAttributes,
                                Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        try {
            java.time.format.DateTimeFormatter formatter = new java.time.format.DateTimeFormatterBuilder()
                    .appendPattern("yyyy-MM-dd'T'HH:mm")
                    .optionalStart()
                    .appendPattern(":ss")
                    .optionalEnd()
                    .toFormatter();
            LocalDateTime dueDate = LocalDateTime.parse(dueDateStr, formatter);
            lecturerService.createAssignment(caId, title, description, attachmentUrl, maxMarks, dueDate);
            redirectAttributes.addFlashAttribute("successMessage", "Assignment posted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error parsing due date. Please use correct format.");
        }
        return "redirect:/lecturer/course/" + caId;
    }

    @GetMapping("/assignment/{asmId}/submissions")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String viewSubmissions(Model model, @PathVariable UUID asmId, Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        Assignment assignment = lecturerService.getAssignmentById(asmId);
        List<AssignmentSubmission> submissions = lecturerService.getSubmissionsForAssignment(asmId);
        List<Map<String, Object>> submissionDetails = new ArrayList<>();
        
        for (AssignmentSubmission sub : submissions) {
            Map<String, Object> item = new HashMap<>();
            item.put("submission", sub);
            try {
                Student student = studentService.getStudentById(sub.getStudentId());
                item.put("studentName", student.getName());
            } catch (Exception e) {
                item.put("studentName", "Unknown Student");
            }
            submissionDetails.add(item);
        }

        model.addAttribute("lecturer", lecturerOpt.get());
        model.addAttribute("assignment", assignment);
        model.addAttribute("courseAssignmentId", assignment.getCourseAssignmentId());
        model.addAttribute("assignmentId", asmId);
        model.addAttribute("submissions", submissionDetails);
        return "lecturer/submissions-grading";
    }

    @PostMapping("/submission/{subId}/grade")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String gradeSubmission(@PathVariable UUID subId,
                                  @RequestParam UUID assignmentId,
                                  @RequestParam BigDecimal marks,
                                  @RequestParam String feedback,
                                  RedirectAttributes redirectAttributes,
                                  Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        try {
            lecturerService.gradeAssignment(subId, marks, feedback, lecturerOpt.get().getId());
            redirectAttributes.addFlashAttribute("successMessage", "Submission graded successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/assignment/" + assignmentId + "/submissions";
    }

    // --- Exam Management ---

    @PostMapping("/course/{caId}/exam")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String createExam(@PathVariable UUID caId,
                              @RequestParam String examType,
                              @RequestParam String title,
                              @RequestParam(required = false) String description,
                              @RequestParam int timeLimitMinutes,
                              @RequestParam BigDecimal maxMarks,
                              @RequestParam(required = false) String examDateStr,
                              @RequestParam(required = false) String startTimeStr,
                              @RequestParam(required = false) String location,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            LocalDate examDate = examDateStr != null && !examDateStr.isBlank()
                    ? LocalDate.parse(examDateStr) : null;
            LocalTime startTime = startTimeStr != null && !startTimeStr.isBlank()
                    ? LocalTime.parse(startTimeStr) : null;
            lmsService.createExam(caId, examType, title, description,
                    timeLimitMinutes, maxMarks, examDate, startTime, location);
            redirectAttributes.addFlashAttribute("successMessage", "Exam created successfully! Add questions then activate it.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + caId;
    }

    @PostMapping("/exam/{examId}/question")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String addQuestion(@PathVariable UUID examId,
                               @RequestParam String questionText,
                               @RequestParam String questionType,
                               @RequestParam(required = false) String optionA,
                               @RequestParam(required = false) String optionB,
                               @RequestParam(required = false) String optionC,
                               @RequestParam(required = false) String optionD,
                               @RequestParam(required = false) String correctOption,
                               @RequestParam BigDecimal marks,
                               @RequestParam UUID courseAssignmentId,
                               RedirectAttributes redirectAttributes,
                               Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.addQuestionToExam(examId, questionText, questionType,
                    optionA, optionB, optionC, optionD, correctOption, marks);
            redirectAttributes.addFlashAttribute("successMessage", "Question added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/exam/{examId}/activate")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String activateExam(@PathVariable UUID examId,
                                @RequestParam UUID courseAssignmentId,
                                RedirectAttributes redirectAttributes,
                                Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.activateExam(examId);
            redirectAttributes.addFlashAttribute("successMessage", "Exam activated! Students can now sit for it.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/exam/{examId}/update")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String updateExam(@PathVariable UUID examId,
                              @RequestParam UUID courseAssignmentId,
                              @RequestParam String examType,
                              @RequestParam String title,
                              @RequestParam(required = false) String description,
                              @RequestParam int timeLimitMinutes,
                              @RequestParam BigDecimal maxMarks,
                              @RequestParam(required = false) String examDateStr,
                              @RequestParam(required = false) String startTimeStr,
                              @RequestParam(required = false) String location,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            LocalDate examDate = examDateStr != null && !examDateStr.isBlank()
                    ? LocalDate.parse(examDateStr) : null;
            LocalTime startTime = startTimeStr != null && !startTimeStr.isBlank()
                    ? LocalTime.parse(startTimeStr) : null;
            lmsService.updateExam(examId, examType, title, description,
                    timeLimitMinutes, maxMarks, examDate, startTime, location);
            redirectAttributes.addFlashAttribute("successMessage", "Exam updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/exam/{examId}/delete")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String deleteExam(@PathVariable UUID examId,
                              @RequestParam UUID courseAssignmentId,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.deleteExam(examId);
            redirectAttributes.addFlashAttribute("successMessage", "Exam deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    // --- Exam Grading ---

    @GetMapping("/exam/{examId}/submissions")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String viewExamSubmissions(Model model, @PathVariable UUID examId, Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";

        Exam exam = lmsService.getExamById(examId);
        List<ExamAttempt> attempts = lecturerService.getSubmissionsForExam(examId);

        List<Map<String, Object>> attemptDetails = new ArrayList<>();
        for (ExamAttempt attempt : attempts) {
            Map<String, Object> item = new HashMap<>();
            try {
                Student student = studentService.getStudentById(attempt.getStudentId());
                item.put("studentName", student.getName());
            } catch (Exception e) {
                item.put("studentName", "Unknown");
            }
            List<ExamAnswer> answers = examAnswerRepository.findByExamAttemptId(attempt.getId());
            List<ExamQuestion> questions = examQuestionRepository.findByExamId(examId);

            boolean hasDescriptive = questions.stream()
                    .anyMatch(q -> "DESCRIPTIVE".equalsIgnoreCase(q.getQuestionType()));
            boolean allGraded = answers.stream().allMatch(ExamAnswer::isGraded);

            item.put("attempt", attempt);
            item.put("answers", answers);
            item.put("questions", questions);
            item.put("hasDescriptive", hasDescriptive);
            item.put("allGraded", allGraded);
            attemptDetails.add(item);
        }

        model.addAttribute("lecturer", resolveCurrentLecturer(authentication).orElse(null));
        model.addAttribute("exam", exam);
        model.addAttribute("attempts", attemptDetails);
        return "lecturer/exam-grading";
    }

    @PostMapping("/exam/grade-question")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String gradeExamQuestion(@RequestParam UUID attemptId,
                                     @RequestParam UUID questionId,
                                     @RequestParam BigDecimal marks,
                                     @RequestParam UUID examId,
                                     RedirectAttributes redirectAttributes,
                                     Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lecturerService.gradeExamAttemptQuestion(attemptId, questionId, marks, lecturerOpt.get().getId());
            redirectAttributes.addFlashAttribute("successMessage", "Question graded successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/exam/" + examId + "/submissions";
    }

    // --- Quiz Management ---

    @PostMapping("/course/{caId}/quiz")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String createQuiz(@PathVariable UUID caId,
                              @RequestParam String title,
                              @RequestParam(required = false) String description,
                              @RequestParam int timeLimitMinutes,
                              @RequestParam BigDecimal maxMarks,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.createQuiz(caId, title, description, timeLimitMinutes, maxMarks);
            redirectAttributes.addFlashAttribute("successMessage", "Quiz created successfully! Add questions then activate it.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + caId;
    }

    @PostMapping("/quiz/{quizId}/question")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String addQuizQuestion(@PathVariable UUID quizId,
                                   @RequestParam String questionText,
                                   @RequestParam String optionA,
                                   @RequestParam String optionB,
                                   @RequestParam String optionC,
                                   @RequestParam String optionD,
                                   @RequestParam String correctOption,
                                   @RequestParam BigDecimal marks,
                                   @RequestParam UUID courseAssignmentId,
                                   RedirectAttributes redirectAttributes,
                                   Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.addQuestionToQuiz(quizId, questionText, optionA, optionB, optionC, optionD, correctOption, marks);
            redirectAttributes.addFlashAttribute("successMessage", "Question added to quiz successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/quiz/{quizId}/activate")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String activateQuiz(@PathVariable UUID quizId,
                                @RequestParam UUID courseAssignmentId,
                                RedirectAttributes redirectAttributes,
                                Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.activateQuiz(quizId);
            redirectAttributes.addFlashAttribute("successMessage", "Quiz activated! Students can now attempt it.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/quiz/{quizId}/update")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String updateQuiz(@PathVariable UUID quizId,
                              @RequestParam UUID courseAssignmentId,
                              @RequestParam String title,
                              @RequestParam(required = false) String description,
                              @RequestParam int timeLimitMinutes,
                              @RequestParam BigDecimal maxMarks,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.updateQuiz(quizId, title, description, timeLimitMinutes, maxMarks);
            redirectAttributes.addFlashAttribute("successMessage", "Quiz updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @PostMapping("/quiz/{quizId}/delete")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String deleteQuiz(@PathVariable UUID quizId,
                              @RequestParam UUID courseAssignmentId,
                              RedirectAttributes redirectAttributes,
                              Authentication authentication) {
        Optional<Lecturer> lecturerOpt = resolveCurrentLecturer(authentication);
        if (lecturerOpt.isEmpty()) return "redirect:/login";
        try {
            lmsService.deleteQuiz(quizId);
            redirectAttributes.addFlashAttribute("successMessage", "Quiz deleted successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAuthority('notification:read')")
    public String lecturerNotifications() {
        return "lecturer/notifications";
    }

    @PostMapping("/students/{studentId}/promote")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public String lecturerPromoteStudent(@PathVariable UUID studentId,
                                          @RequestParam UUID courseAssignmentId,
                                          RedirectAttributes ra) {
        try {
            boolean promoted = lmsService.evaluateAndPromoteStudent(studentId);
            if (promoted) {
                ra.addFlashAttribute("successMessage", "Student promoted to next semester successfully!");
            } else {
                ra.addFlashAttribute("errorMessage", "Promotion failed. Ensure all courses have graded final exams with ≥50% score.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        }
        return "redirect:/lecturer/course/" + courseAssignmentId;
    }

    @GetMapping("/student/{studentId}/transcript")
    @PreAuthorize("hasAuthority('lecturer:read')")
    public String lecturerViewTranscript(@PathVariable UUID studentId, Model model) {
        try {
            Student student = studentService.getStudentById(studentId);
            Map<String, Object> transcript = transcriptService.getTranscript(studentId);
            model.addAttribute("targetStudent", student);
            model.addAttribute("semesterSubjects", transcript.get("semesterSubjects"));
            model.addAttribute("semesterGpas", transcript.get("semesterGpas"));
            model.addAttribute("cumulativeGpa", transcript.get("cumulativeGpa"));
            model.addAttribute("totalCreditsEarned", transcript.get("totalCreditsEarned"));
            model.addAttribute("totalCreditsAttempted", transcript.get("totalCreditsAttempted"));
            return "admin/transcript";
        } catch (Exception e) {
            return "redirect:/lecturer/dashboard";
        }
    }
}
