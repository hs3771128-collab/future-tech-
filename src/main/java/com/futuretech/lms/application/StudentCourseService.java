package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.finance.infrastructure.persistence.FeeInvoiceRepository;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.Exam;
import com.futuretech.lms.domain.ExamAttempt;
import com.futuretech.lms.infrastructure.persistence.ExamAttemptRepository;
import com.futuretech.lms.infrastructure.persistence.ExamRepository;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class StudentCourseService {

    private static final Logger log = LoggerFactory.getLogger(StudentCourseService.class);

    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;

    public StudentCourseService(AcademicsService academicsService,
                                StudentService studentService,
                                FeeInvoiceRepository feeInvoiceRepository,
                                CourseAssignmentRepository courseAssignmentRepository,
                                ExamRepository examRepository,
                                ExamAttemptRepository examAttemptRepository) {
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.feeInvoiceRepository = feeInvoiceRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
    }

    public List<Subject> getStudentActiveCourses(UUID studentId) {
        Student student = studentService.getStudentById(studentId);
        if (student == null) return Collections.emptyList();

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

    public List<Map<String, Object>> getStudentDateSheet(UUID studentId) {
        List<Subject> subjects = getStudentActiveCourses(studentId);
        List<UUID> caIds = new ArrayList<>();
        Map<UUID, Subject> caSubjectMap = new HashMap<>();
        Map<UUID, UUID> caSubjectIdMap = new HashMap<>();

        for (Subject subject : subjects) {
            List<CourseAssignment> list = courseAssignmentRepository.findBySubjectId(subject.getId());
            Optional<CourseAssignment> ca = list.stream().filter(CourseAssignment::isActive).findFirst();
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
}
