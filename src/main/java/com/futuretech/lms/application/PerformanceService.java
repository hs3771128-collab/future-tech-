package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.*;
import com.futuretech.lms.infrastructure.persistence.*;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional
public class PerformanceService {

    private final LectureRepository lectureRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final CourseResultRepository courseResultRepository;
    private final AcademicsService academicsService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final QuizService quizService;
    private final ExamService examService;

    public PerformanceService(LectureRepository lectureRepository,
                              AssignmentRepository assignmentRepository,
                              AssignmentSubmissionRepository assignmentSubmissionRepository,
                              QuizRepository quizRepository,
                              QuizAttemptRepository quizAttemptRepository,
                              ExamRepository examRepository,
                              ExamAttemptRepository examAttemptRepository,
                              CourseAssignmentRepository courseAssignmentRepository,
                              CourseResultRepository courseResultRepository,
                              AcademicsService academicsService,
                              StudentService studentService,
                              AttendanceService attendanceService,
                              QuizService quizService,
                              ExamService examService) {
        this.lectureRepository = lectureRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentSubmissionRepository = assignmentSubmissionRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.courseResultRepository = courseResultRepository;
        this.academicsService = academicsService;
        this.studentService = studentService;
        this.attendanceService = attendanceService;
        this.quizService = quizService;
        this.examService = examService;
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

            report.put("attendance", attendanceService.getStudentAttendanceSummary(studentId, caId));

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

            report.put("midExam", examService.buildExamReport(studentId, caId, "MID"));
            report.put("finalExam", examService.buildExamReport(studentId, caId, "FINAL"));

            List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(studentId);
            Optional<CourseResult> cr = enrollments.stream()
                    .filter(e -> e.getSubjects() != null && e.getSubjects().contains(subject))
                    .findFirst()
                    .flatMap(e -> courseResultRepository
                            .findByStudentIdAndSubjectIdAndEnrollmentId(studentId, subject.getId(), e.getId()));
            report.put("courseResult", cr.orElse(null));

            subjectReports.add(report);
        }

        subjectReports.sort(Comparator.comparingInt(
                (Map<String, Object> r) -> ((Subject) r.get("subject")).getSemesterNumber())
                .thenComparing(r -> ((Subject) r.get("subject")).getSubjectName()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("student", student);
        result.put("subjects", subjectReports);
        return result;
    }

    private List<Subject> getStudentActiveCourses(UUID studentId) {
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
            }
        }
        return Collections.emptyList();
    }

    private List<CourseAssignment> getActiveCourseAssignments(UUID subjectId) {
        List<CourseAssignment> list = courseAssignmentRepository.findBySubjectId(subjectId);
        return list.stream().filter(CourseAssignment::isActive).collect(java.util.stream.Collectors.toList());
    }
}
