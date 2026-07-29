package com.futuretech.lms.application;

import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.AssignmentSubmission;
import com.futuretech.lms.infrastructure.persistence.AssignmentRepository;
import com.futuretech.lms.infrastructure.persistence.AssignmentSubmissionRepository;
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
public class AssignmentService {

    private static final Logger log = LoggerFactory.getLogger(AssignmentService.class);

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final StudentService studentService;
    private final ApplicationEventPublisher eventPublisher;

    public AssignmentService(AssignmentRepository assignmentRepository,
                             AssignmentSubmissionRepository assignmentSubmissionRepository,
                             CourseAssignmentRepository courseAssignmentRepository,
                             StudentService studentService,
                             ApplicationEventPublisher eventPublisher) {
        this.assignmentRepository = assignmentRepository;
        this.assignmentSubmissionRepository = assignmentSubmissionRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.studentService = studentService;
        this.eventPublisher = eventPublisher;
    }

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

    public Assignment getAssignmentById(UUID id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found: " + id));
    }

    public List<Assignment> getAssignmentsByCourseAssignment(UUID courseAssignmentId) {
        return assignmentRepository.findByCourseAssignmentId(courseAssignmentId);
    }

    public List<AssignmentSubmission> getSubmissionsForAssignment(UUID assignmentId) {
        return assignmentSubmissionRepository.findByAssignmentId(assignmentId);
    }

    public AssignmentSubmission gradeAssignment(UUID submissionId, BigDecimal marks, String feedback, UUID graderLecturerId) {
        log.info("Grading submission {} with marks {} by lecturer {}", submissionId, marks, graderLecturerId);
        AssignmentSubmission submission = assignmentSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + submissionId));

        Assignment assignment = assignmentRepository.findById(submission.getAssignmentId())
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));

        if (marks.compareTo(assignment.getMaxMarks()) > 0) {
            throw new IllegalArgumentException("Marks obtained cannot exceed max marks: " + assignment.getMaxMarks());
        }

        submission.setMarksObtained(marks);
        submission.setLecturerFeedback(feedback);
        submission.setStatus("GRADED");
        submission.setGradedAt(LocalDateTime.now());

        AssignmentSubmission saved = assignmentSubmissionRepository.save(submission);

        try {
            Student student = studentService.getStudentById(saved.getStudentId());
            if (student != null) {
                eventPublisher.publishEvent(new NotificationEvent(
                    student.getUserId(),
                    "Assignment Graded: " + assignment.getTitle(),
                    "Your submission for \"" + assignment.getTitle() + "\" has been graded. Score: " + marks + "/" + assignment.getMaxMarks(),
                    NotificationType.LMS,
                    "/student/lms/dashboard",
                    "ASSIGNMENT_SUBMISSION",
                    saved.getId()
                ));
            }
        } catch (Exception e) {
            log.warn("Failed to send grading notification for submission {}: {}", submissionId, e.getMessage());
        }

        return saved;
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

    private String studentDisplay(UUID studentId) {
        try {
            Student s = studentService.getStudentById(studentId);
            return s.getName() + " (" + s.getRollNumber() + ")";
        } catch (Exception e) {
            return studentId.toString();
        }
    }
}
