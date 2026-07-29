package com.futuretech.lecturer.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Subject;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.lecturer.api.dto.LecturerRegisterRequest;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.domain.Lecturer;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lecturer.infrastructure.persistence.LecturerRepository;
import com.futuretech.lms.application.LmsService;
import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.AssignmentSubmission;
import com.futuretech.lms.domain.Attendance;
import com.futuretech.lms.domain.ExamAttempt;
import com.futuretech.lms.domain.Lecture;
import com.futuretech.lms.infrastructure.persistence.AttendanceRepository;
import com.futuretech.notification.application.event.NotificationEvent;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class LecturerService {
    
    private final LecturerRepository lecturerRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final LmsService lmsService;
    private final ApplicationEventPublisher eventPublisher;
    private static final Logger log = LoggerFactory.getLogger(LecturerService.class);

    public LecturerService(LecturerRepository lecturerRepository,
                           CourseAssignmentRepository courseAssignmentRepository,
                           AttendanceRepository attendanceRepository,
                           UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder,
                           AcademicsService academicsService,
                           StudentService studentService,
                           LmsService lmsService,
                           ApplicationEventPublisher eventPublisher) {
        this.lecturerRepository = lecturerRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.lmsService = lmsService;
        this.eventPublisher = eventPublisher;
    }

    // --- Lecturer Profile Actions ---
    
    public List<Lecturer> getAllLecturers() {
        return lecturerRepository.findAll();
    }

    public long countLecturers() {
        return lecturerRepository.count();
    }

    public Lecturer getLecturerById(UUID id) {
        return lecturerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lecturer not found: " + id));
    }
    
    public Optional<Lecturer> getLecturerByUserId(UUID userId) {
        return lecturerRepository.findByUserId(userId);
    }
    
    public Lecturer createLecturer(Lecturer lecturer) {
        log.info("Creating lecturer: name={}, email={}", lecturer.getName(), lecturer.getEmail());
        if (lecturerRepository.existsByEmailIgnoreCase(lecturer.getEmail())) {
            throw new IllegalArgumentException("Email already registered: " + lecturer.getEmail());
        }
        return lecturerRepository.save(lecturer);
    }

    public Lecturer registerLecturer(LecturerRegisterRequest request) {
        log.info("Registering lecturer: name={}, email={}", request.name(), request.email());
        if (userRepository.existsByUsername(request.email()) || userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("A user account with this email address already exists.");
        }
        if (lecturerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("A lecturer profile with this email address already exists.");
        }

        Role lecturerRole = roleRepository.findByName("LECTURER")
                .orElseThrow(() -> new IllegalStateException("LECTURER role not found in database."));

        User user = new User();
        user.setUsername(request.email());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setEnabled(true);
        user.addRole(lecturerRole);
        userRepository.save(user);

        Lecturer lecturer = Lecturer.builder()
                .userId(user.getId())
                .name(request.name())
                .email(request.email())
                .department(request.department())
                .designation(request.designation())
                .phone(request.phone())
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
        return lecturerRepository.save(lecturer);
    }

    public void deleteLecturer(UUID id) {
        log.info("Deleting lecturer {}", id);
        Lecturer lecturer = lecturerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Lecturer not found with ID: " + id));

        List<Attendance> attendanceRecords = attendanceRepository.findByMarkedBy(id);
        attendanceRecords.forEach(a -> a.setMarkedBy(null));
        attendanceRepository.saveAll(attendanceRecords);

        List<CourseAssignment> assignments = courseAssignmentRepository.findByLecturerId(id);
        courseAssignmentRepository.deleteAll(assignments);

        lecturerRepository.delete(lecturer);

        userRepository.findById(lecturer.getUserId()).ifPresent(userRepository::delete);
    }

    // --- Course Assignment Actions ---
    
    public CourseAssignment assignCourse(UUID lecturerId, UUID subjectId, String semesterCode) {
        log.info("Assigning lecturer {} to subject {} semester {}", lecturerId, subjectId, semesterCode);
        // Verify lecturer exists
        Lecturer lecturer = getLecturerById(lecturerId);
        // Verify subject exists
        academicsService.getSubjectById(subjectId);
        
        Optional<CourseAssignment> existing = courseAssignmentRepository
                .findByLecturerIdAndSubjectIdAndSemesterCode(lecturerId, subjectId, semesterCode);
        if (existing.isPresent()) {
            CourseAssignment ca = existing.get();
            ca.setActive(true);
            return courseAssignmentRepository.save(ca);
        }
        
        CourseAssignment ca = CourseAssignment.builder()
                .lecturer(lecturer)
                .subjectId(subjectId)
                .semesterCode(semesterCode)
                .active(true)
                .build();
        return courseAssignmentRepository.save(ca);
    }
    
    public List<CourseAssignment> getAssignedCoursesByLecturer(UUID lecturerId) {
        return courseAssignmentRepository.findByLecturerIdAndActiveTrue(lecturerId);
    }
    
    // --- Lecture Content Actions (delegated to LMS) ---
    
    public Lecture addLecture(UUID courseAssignmentId, String title, String description, 
                              String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        Lecture saved = lmsService.createLecture(courseAssignmentId, title, description,
                videoUrl, attachmentUrl, weekNumber, lectureOrder);

        String lectureLink = courseAssignmentRepository.findById(courseAssignmentId)
                .map(ca -> "/student/lms/course/" + ca.getSubjectId().toString())
                .orElse("/student/lms/dashboard");
        notifyEnrolledStudents(courseAssignmentId, "New Lecture: " + title,
                "A new lecture \"" + title + "\" (Week " + weekNumber + ") has been posted.",
                lectureLink, "LECTURE", saved.getId());

        return saved;
    }
    
    public void deleteLecture(UUID lectureId) {
        lmsService.deactivateLecture(lectureId);
    }

    public void updateLecture(UUID lectureId, String title, String description,
                               String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        lmsService.updateLecture(lectureId, title, description,
                videoUrl, attachmentUrl, weekNumber, lectureOrder);
    }

    public List<Lecture> getLecturesByCourse(UUID courseAssignmentId) {
        return lmsService.getLecturesByCourseAssignment(courseAssignmentId);
    }
    
    // --- Assignment Management Actions (delegated to LMS) ---
    
    public Assignment createAssignment(UUID courseAssignmentId, String title, String description,
                                       String attachmentUrl, BigDecimal maxMarks, LocalDateTime dueDate) {
        Assignment saved = lmsService.createAssignment(courseAssignmentId, title, description,
                attachmentUrl, maxMarks, dueDate);

        notifyEnrolledStudents(courseAssignmentId, "New Assignment: " + title,
                "A new assignment \"" + title + "\" (Max Marks: " + maxMarks + ", Due: " + dueDate.toLocalDate() + ") has been posted.",
                "/student/lms/dashboard", "ASSIGNMENT", saved.getId());

        return saved;
    }
    
    public List<Assignment> getAssignmentsByCourse(UUID courseAssignmentId) {
        return lmsService.getAssignmentsByCourseAssignment(courseAssignmentId);
    }
    
    public Assignment getAssignmentById(UUID id) {
        return lmsService.getAssignmentById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + id));
    }
    
    public List<AssignmentSubmission> getSubmissionsForAssignment(UUID assignmentId) {
        return lmsService.getSubmissionsForAssignment(assignmentId);
    }
    
    public AssignmentSubmission gradeAssignment(UUID submissionId, BigDecimal marks, String feedback, UUID graderLecturerId) {
        return lmsService.gradeAssignment(submissionId, marks, feedback, graderLecturerId);
    }
    
    // --- Manual Exam Grading Actions (delegated to LMS) ---
    
    public List<ExamAttempt> getSubmissionsForExam(UUID examId) {
        return lmsService.getSubmissionsForExam(examId);
    }
    
    public ExamAttempt gradeExamAttemptQuestion(UUID examAttemptId, UUID questionId, BigDecimal score, UUID lecturerId) {
        return lmsService.gradeExamAttemptQuestion(examAttemptId, questionId, score, lecturerId);
    }

    private void notifyEnrolledStudents(UUID courseAssignmentId, String title, String message,
                                         String link, String relatedType, UUID relatedId) {
        try {
            CourseAssignment ca = courseAssignmentRepository.findById(courseAssignmentId).orElse(null);
            if (ca == null) {
                log.warn("notifyEnrolledStudents: CourseAssignment not found for id={}", courseAssignmentId);
                return;
            }
            List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(ca.getSubjectId());
            if (studentIds.isEmpty()) {
                log.warn("notifyEnrolledStudents: No enrolled students found for subjectId={} (caId={})", ca.getSubjectId(), courseAssignmentId);
            }
            for (UUID studentId : studentIds) {
                try {
                    Student student = studentService.getStudentById(studentId);
                    if (student != null) {
                        eventPublisher.publishEvent(new NotificationEvent(
                            student.getUserId(),
                            title,
                            message,
                            NotificationType.LMS,
                            link,
                            relatedType,
                            relatedId
                        ));
                    }
                } catch (Exception e) {
                    log.warn("notifyEnrolledStudents: Failed to notify student {}: {}", studentId, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("notifyEnrolledStudents: Failed for caId={}: {}", courseAssignmentId, e.getMessage());
        }
    }
}
