package com.futuretech.lecturer.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lecturer.application.LecturerService;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.application.AttendanceService;
import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.AssignmentSubmission;
import com.futuretech.lms.domain.ExamAttempt;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import com.futuretech.student.infrastructure.persistence.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/lecturer")
@PreAuthorize("hasRole('LECTURER')")
public class LecturerRestController {

    private static final Logger log = LoggerFactory.getLogger(LecturerRestController.class);

    private final LecturerService lecturerService;
    private final StudentService studentService;
    private final UserRepository userRepository;
    private final AcademicsService academicsService;
    private final AttendanceService attendanceService;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final StudentRepository studentRepository;

    public LecturerRestController(LecturerService lecturerService, StudentService studentService,
                                  UserRepository userRepository, AcademicsService academicsService,
                                  AttendanceService attendanceService,
                                  CourseAssignmentRepository courseAssignmentRepository,
                                  StudentRepository studentRepository) {
        this.lecturerService = lecturerService;
        this.studentService = studentService;
        this.userRepository = userRepository;
        this.academicsService = academicsService;
        this.attendanceService = attendanceService;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.studentRepository = studentRepository;
    }

    private com.futuretech.lecturer.domain.Lecturer getCurrentLecturer(Authentication auth) {
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .map(User::getId)
                .flatMap(lecturerService::getLecturerByUserId)
                .orElseThrow(() -> new IllegalArgumentException("Lecturer profile not found"));
    }

    @GetMapping("/courses")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCourses(Authentication auth) {
        try {
            var lecturer = getCurrentLecturer(auth);
            List<CourseAssignment> assignments = lecturerService.getAssignedCoursesByLecturer(lecturer.getId());
            log.info("Lecturer {} fetched {} courses", auth.getName(), assignments.size());
            List<Map<String, Object>> list = assignments.stream().map(a -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", a.getId().toString());
                var subject = academicsService.getSubjectById(a.getSubjectId());
                m.put("subjectCode", subject.getSubjectCode());
                m.put("subjectName", subject.getSubjectName());
                m.put("semesterCode", a.getSemesterCode());
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Courses retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch courses for lecturer {}: {}", auth.getName(), e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch courses"));
        }
    }

    @GetMapping("/courses/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCourseDetails(
            @PathVariable UUID id, Authentication auth) {
        try {
            var lecturer = getCurrentLecturer(auth);
            CourseAssignment assignment = courseAssignmentRepository.findById(id).orElse(null);
            if (assignment == null || !assignment.getLecturer().getId().equals(lecturer.getId())) {
                log.warn("Course {} not found or not assigned to lecturer {}", id, auth.getName());
                return ResponseEntity.notFound().build();
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", assignment.getId().toString());
            var subject = academicsService.getSubjectById(assignment.getSubjectId());
            m.put("subjectCode", subject.getSubjectCode());
            m.put("subjectName", subject.getSubjectName());
            m.put("semesterCode", assignment.getSemesterCode());
            log.debug("Course details retrieved for {}", id);
            return ResponseEntity.ok(ApiResponse.success("Course details retrieved", m));
        } catch (Exception e) {
            log.error("Failed to fetch course details {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch course details"));
        }
    }

    @GetMapping("/courses/{id}/students")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCourseStudents(@PathVariable UUID id) {
        try {
            CourseAssignment assignment = courseAssignmentRepository.findById(id).orElse(null);
            if (assignment == null) {
                log.warn("Course {} not found for students fetch", id);
                return ResponseEntity.notFound().build();
            }
            List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(assignment.getSubjectId());
            List<Student> students = studentRepository.findAllById(studentIds);
            log.info("Fetched {} students for course {}", students.size(), id);
            List<Map<String, Object>> list = students.stream().map(s -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", s.getId().toString());
                m.put("name", s.getName());
                m.put("rollNumber", s.getRollNumber());
                m.put("email", s.getEmail());
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Students retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch students for course {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch students"));
        }
    }

    @PostMapping("/attendance")
    public ResponseEntity<ApiResponse<Map<String, Object>>> markAttendance(
            @RequestBody Map<String, Object> body, Authentication auth) {
        try {
            var lecturer = getCurrentLecturer(auth);
            UUID lectureId = UUID.fromString((String) body.get("lectureId"));
            @SuppressWarnings("unchecked")
            List<String> presentIds = (List<String>) body.get("presentStudentIds");

            Map<UUID, String> studentStatuses = new HashMap<>();
            for (String id : presentIds) {
                studentStatuses.put(UUID.fromString(id), "PRESENT");
            }
            attendanceService.markBulkAttendance(lectureId, lecturer.getId(), studentStatuses);

            Map<String, Object> result = new HashMap<>();
            result.put("marked", presentIds.size());
            log.info("Attendance marked for lecture {} by {}: {} students", lectureId, auth.getName(), presentIds.size());
            return ResponseEntity.ok(ApiResponse.success("Attendance marked", result));
        } catch (Exception e) {
            log.error("Failed to mark attendance: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to mark attendance"));
        }
    }

    @GetMapping("/submissions")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getSubmissions(
            @RequestParam(required = false) UUID assignmentId, Authentication auth) {
        try {
            if (assignmentId == null) {
                return ResponseEntity.ok(ApiResponse.success("No submissions", List.of()));
            }
            List<AssignmentSubmission> submissions = lecturerService.getSubmissionsForAssignment(assignmentId);
            log.info("Lecturer {} fetched {} submissions for assignment {}", auth.getName(), submissions.size(), assignmentId);
            List<Map<String, Object>> list = submissions.stream().map(s -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", s.getId().toString());
                String studentName = "";
                String studentRoll = "";
                try {
                    Student student = studentService.getStudentById(s.getStudentId());
                    if (student != null) {
                        studentName = student.getName();
                        studentRoll = student.getRollNumber();
                    }
                } catch (Exception ignored) {}
                m.put("studentName", studentName);
                m.put("studentRoll", studentRoll);
                m.put("fileUrl", s.getSubmissionUrl());
                m.put("submittedAt", s.getSubmittedAt() != null ? s.getSubmittedAt().toString() : null);
                m.put("marks", s.getMarksObtained());
                m.put("feedback", s.getLecturerFeedback());
                m.put("status", s.getStatus());
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Submissions retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch submissions for assignment {}: {}", assignmentId, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch submissions"));
        }
    }

    @PostMapping("/submissions/{id}/grade")
    public ResponseEntity<ApiResponse<Map<String, Object>>> gradeSubmission(
            @PathVariable UUID id, @RequestBody Map<String, Object> body,
            Authentication auth) {
        try {
            var lecturer = getCurrentLecturer(auth);
            BigDecimal marks = BigDecimal.valueOf(Double.parseDouble(body.get("marks").toString()));
            String feedback = (String) body.get("feedback");
            AssignmentSubmission submission = lecturerService.gradeAssignment(id, marks, feedback, lecturer.getId());
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", submission.getId().toString());
            result.put("marks", submission.getMarksObtained());
            result.put("feedback", submission.getLecturerFeedback());
            log.info("Submission {} graded by {} with marks {}", id, auth.getName(), marks);
            return ResponseEntity.ok(ApiResponse.success("Submission graded", result));
        } catch (Exception e) {
            log.error("Failed to grade submission {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to grade submission"));
        }
    }

    @GetMapping("/exams/{id}/submissions")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getExamSubmissions(
            @PathVariable UUID id, Authentication auth) {
        try {
            List<ExamAttempt> attempts = lecturerService.getSubmissionsForExam(id);
            log.info("Lecturer {} fetched {} exam submissions for exam {}", auth.getName(), attempts.size(), id);
            List<Map<String, Object>> list = attempts.stream().map(a -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", a.getId().toString());
                String studentName = "";
                String studentRoll = "";
                try {
                    Student student = studentService.getStudentById(a.getStudentId());
                    if (student != null) {
                        studentName = student.getName();
                        studentRoll = student.getRollNumber();
                    }
                } catch (Exception ignored) {}
                m.put("studentName", studentName);
                m.put("studentRoll", studentRoll);
                m.put("totalScore", a.getScore());
                m.put("submittedAt", a.getSubmittedAt() != null ? a.getSubmittedAt().toString() : null);
                return m;
            }).toList();
            return ResponseEntity.ok(ApiResponse.success("Exam submissions retrieved", list));
        } catch (Exception e) {
            log.error("Failed to fetch exam submissions for exam {}: {}", id, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(ApiResponse.error("Failed to fetch exam submissions"));
        }
    }
}
