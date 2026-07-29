package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.finance.infrastructure.persistence.FeeInvoiceRepository;
import com.futuretech.lms.domain.CourseResult;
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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class PromotionService {

    private static final Logger log = LoggerFactory.getLogger(PromotionService.class);

    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final TranscriptService transcriptService;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PromotionService(AcademicsService academicsService,
                            StudentService studentService,
                            TranscriptService transcriptService,
                            FeeInvoiceRepository feeInvoiceRepository,
                            ApplicationEventPublisher eventPublisher) {
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.transcriptService = transcriptService;
        this.feeInvoiceRepository = feeInvoiceRepository;
        this.eventPublisher = eventPublisher;
    }

    public boolean evaluateAndPromoteStudent(UUID studentId) {
        log.info("Evaluating and promoting student {}", studentDisplay(studentId));
        Student student = studentService.getStudentById(studentId);
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
        List<Subject> activeSubjects = getStudentActiveCourses(student);

        if (activeSubjects.isEmpty()) return false;

        int currentSemester = student.getEntrySemester() != null ? student.getEntrySemester() : 1;
        int newSemester = currentSemester + 1;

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

        if (program != null && currentSemester >= totalSemesters) return false;

        UUID activeEnrollmentId = null;
        for (Enrollment enr : enrollments) {
            if (enr.getEntrySemester() == currentSemester && "ACTIVE".equalsIgnoreCase(enr.getStatus().name())) {
                activeEnrollmentId = enr.getId();
                break;
            }
        }
        if (activeEnrollmentId == null) {
            for (Enrollment enr : enrollments) {
                if (enr.getSubjects() != null && !enr.getSubjects().isEmpty()) {
                    activeEnrollmentId = enr.getId();
                    break;
                }
            }
        }
        if (activeEnrollmentId == null) return false;

        int courseCount = activeSubjects.size();
        boolean allPassed = true;

        for (Subject subject : activeSubjects) {
            CourseResult cr = transcriptService.computeSubjectResult(studentId, subject.getId(), activeEnrollmentId, currentSemester);
            if (cr == null || !"PASSED".equals(cr.getStatus())) {
                allPassed = false;
            }
        }

        if (!allPassed || courseCount == 0) return false;

        transcriptService.computeSemesterGpa(studentId, currentSemester);

        student.setCurrentSemester(newSemester);
        student.setEntrySemester(newSemester);
        studentService.updateStudent(student.getId(), student);

        if (program != null && newSemester <= totalSemesters) {
            try {
                List<Enrollment> existing = academicsService.getEnrollmentsByStudent(studentId);
                boolean alreadyExists = existing.stream()
                    .anyMatch(e -> e.getSemesterNumber() != null && e.getSemesterNumber() == newSemester);
                if (!alreadyExists) {
                    BigDecimal semesterFee = program.getSemesterFee() != null ? program.getSemesterFee()
                            : program.getProgramFee().divide(BigDecimal.valueOf(totalSemesters), 2, java.math.RoundingMode.HALF_UP);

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

    private List<Subject> getStudentActiveCourses(Student student) {
        if (student == null) return Collections.emptyList();

        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(student.getId());
        Set<Subject> activeSubjects = new HashSet<>();
        for (Enrollment enrollment : enrollments) {
            if ("ACTIVE".equalsIgnoreCase(enrollment.getStatus().name())
                    || "SUBJECTS_CONFIRMED".equalsIgnoreCase(enrollment.getStatus().name())
                    || "INVOICE_GENERATED".equalsIgnoreCase(enrollment.getStatus().name())) {
                try {
                    Set<Subject> subjects = enrollment.getSubjects();
                    if (subjects != null) activeSubjects.addAll(subjects);
                } catch (Exception ignored) {
                }
            }
        }
        if (!activeSubjects.isEmpty()) {
            return activeSubjects.stream().toList();
        }

        int currentSemester = student.getEntrySemester() != null ? student.getEntrySemester() : 1;
        if (student.getAdmittedProgramId() != null) {
            try {
                return academicsService.getSubjectsByProgramAndSemester(
                        student.getAdmittedProgramId(), currentSemester);
            } catch (Exception ignored) {
            }
        }
        return Collections.emptyList();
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
