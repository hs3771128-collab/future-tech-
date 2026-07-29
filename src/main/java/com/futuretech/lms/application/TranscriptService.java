package com.futuretech.lms.application;

import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.lms.domain.*;
import com.futuretech.lms.infrastructure.persistence.*;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class TranscriptService {

    private final CourseResultRepository courseResultRepository;
    private final SemesterGpaRepository semesterGpaRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AcademicsService academicsService;
    private final StudentService studentService;

    public TranscriptService(CourseResultRepository courseResultRepository,
                             SemesterGpaRepository semesterGpaRepository,
                             QuizRepository quizRepository,
                             QuizAttemptRepository quizAttemptRepository,
                             AssignmentRepository assignmentRepository,
                             AssignmentSubmissionRepository assignmentSubmissionRepository,
                             ExamRepository examRepository,
                             ExamAttemptRepository examAttemptRepository,
                             CourseAssignmentRepository courseAssignmentRepository,
                             AcademicsService academicsService,
                             StudentService studentService) {
        this.courseResultRepository = courseResultRepository;
        this.semesterGpaRepository = semesterGpaRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.assignmentRepository = assignmentRepository;
        this.assignmentSubmissionRepository = assignmentSubmissionRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.academicsService = academicsService;
        this.studentService = studentService;
    }

    @Transactional
    public CourseResult computeSubjectResult(UUID studentId, UUID subjectId, UUID enrollmentId, int semesterNumber) {
        Optional<CourseResult> existing = courseResultRepository
                .findByStudentIdAndSubjectIdAndEnrollmentId(studentId, subjectId, enrollmentId);
        if (existing.isPresent()) return existing.get();

        Subject subject = academicsService.getSubjectById(subjectId);
        List<CourseAssignment> cas = courseAssignmentRepository.findBySubjectId(subjectId);
        Optional<CourseAssignment> ca = cas.stream().filter(CourseAssignment::isActive).findFirst();
        if (ca.isEmpty()) return null;

        UUID caId = ca.get().getId();

        // Quiz marks
        List<Quiz> quizzes = quizRepository.findByCourseAssignmentIdAndActiveTrue(caId);
        BigDecimal quizObtained = BigDecimal.ZERO;
        BigDecimal quizMax = BigDecimal.ZERO;
        for (Quiz q : quizzes) {
            Optional<QuizAttempt> attempt = quizAttemptRepository.findByStudentIdAndQuizId(studentId, q.getId());
            if (attempt.isPresent() && "COMPLETED".equals(attempt.get().getStatus()) && attempt.get().getScore() != null) {
                quizObtained = quizObtained.add(attempt.get().getScore());
                quizMax = quizMax.add(q.getMaxMarks() != null ? q.getMaxMarks() : BigDecimal.ZERO);
            }
        }

        // Assignment marks
        List<Assignment> assignments = assignmentRepository.findByCourseAssignmentId(caId);
        BigDecimal assignObtained = BigDecimal.ZERO;
        BigDecimal assignMax = BigDecimal.ZERO;
        for (Assignment a : assignments) {
            Optional<AssignmentSubmission> submission = assignmentSubmissionRepository
                    .findByStudentIdAndAssignmentId(studentId, a.getId());
            if (submission.isPresent() && "GRADED".equals(submission.get().getStatus()) && submission.get().getMarksObtained() != null) {
                assignObtained = assignObtained.add(submission.get().getMarksObtained());
                assignMax = assignMax.add(a.getMaxMarks() != null ? a.getMaxMarks() : BigDecimal.ZERO);
            }
        }

        // Mid exam
        BigDecimal midObtained = BigDecimal.ZERO;
        BigDecimal midMax = BigDecimal.ZERO;
        Optional<Exam> midExam = examRepository.findByCourseAssignmentIdAndExamType(caId, "MID");
        if (midExam.isPresent()) {
            Optional<ExamAttempt> attempt = examAttemptRepository.findByStudentIdAndExamId(studentId, midExam.get().getId());
            if (attempt.isPresent() && "EVALUATED".equals(attempt.get().getStatus()) && attempt.get().getScore() != null) {
                midObtained = midObtained.add(attempt.get().getScore());
                midMax = midMax.add(midExam.get().getMaxMarks() != null ? midExam.get().getMaxMarks() : BigDecimal.ZERO);
            }
        }

        // Final exam
        BigDecimal finalObtained = BigDecimal.ZERO;
        BigDecimal finalMax = BigDecimal.ZERO;
        Optional<Exam> finalExam = examRepository.findByCourseAssignmentIdAndExamType(caId, "FINAL");
        if (finalExam.isPresent()) {
            Optional<ExamAttempt> attempt = examAttemptRepository.findByStudentIdAndExamId(studentId, finalExam.get().getId());
            if (attempt.isPresent() && "EVALUATED".equals(attempt.get().getStatus()) && attempt.get().getScore() != null) {
                finalObtained = finalObtained.add(attempt.get().getScore());
                finalMax = finalMax.add(finalExam.get().getMaxMarks() != null ? finalExam.get().getMaxMarks() : BigDecimal.ZERO);
            }
        }

        // Compute percentages for each component
        BigDecimal quizPct = GradeCalculator.computePercentage(quizObtained, quizMax);
        BigDecimal assignPct = GradeCalculator.computePercentage(assignObtained, assignMax);
        BigDecimal midPct = GradeCalculator.computePercentage(midObtained, midMax);
        BigDecimal finalPct = GradeCalculator.computePercentage(finalObtained, finalMax);

        // Weighted total
        BigDecimal weightedPct = GradeCalculator.computeWeightedTotal(quizPct, assignPct, midPct, finalPct);

        // Maximum possible weighted percentage (100% * weight sum = 100)
        BigDecimal maxWeighted = BigDecimal.valueOf(100);

        String letterGrade = GradeCalculator.computeLetterGrade(weightedPct);
        BigDecimal gpaPoints = GradeCalculator.computeGpaPoints(weightedPct);

        CourseResult result = CourseResult.builder()
                .studentId(studentId)
                .subjectId(subjectId)
                .enrollmentId(enrollmentId)
                .semesterNumber(semesterNumber)
                .quizMarks(quizPct)
                .assignmentMarks(assignPct)
                .midMarks(midPct)
                .finalMarks(finalPct)
                .totalMarks(weightedPct)
                .maxMarks(maxWeighted)
                .percentage(weightedPct)
                .letterGrade(letterGrade)
                .gpaPoints(gpaPoints)
                .creditHours(subject.getCreditHours())
                .status(weightedPct.compareTo(new BigDecimal("50")) >= 0 ? "PASSED" : "FAILED")
                .build();

        return courseResultRepository.save(result);
    }

    @Transactional
    public SemesterGpa computeSemesterGpa(UUID studentId, int semesterNumber) {
        List<CourseResult> results = courseResultRepository.findByStudentIdAndSemesterNumber(studentId, semesterNumber);
        if (results.isEmpty()) return null;

        int totalCreditsAttempted = results.stream().mapToInt(CourseResult::getCreditHours).sum();
        int totalCreditsEarned = results.stream()
                .filter(r -> "PASSED".equals(r.getStatus()))
                .mapToInt(CourseResult::getCreditHours).sum();

        BigDecimal weightedGradePoints = BigDecimal.ZERO;
        for (CourseResult r : results) {
            if (r.getGpaPoints() != null) {
                weightedGradePoints = weightedGradePoints.add(
                        r.getGpaPoints().multiply(BigDecimal.valueOf(r.getCreditHours())));
            }
        }

        BigDecimal semesterGpa = totalCreditsAttempted > 0
                ? weightedGradePoints.divide(BigDecimal.valueOf(totalCreditsAttempted), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // Compute cumulative GPA before this semester
        List<SemesterGpa> previousSemesters = semesterGpaRepository.findByStudentIdOrderBySemesterNumber(studentId);
        BigDecimal cumulativeBefore = BigDecimal.ZERO;
        int totalPrevCredits = 0;
        BigDecimal totalPrevGradePoints = BigDecimal.ZERO;
        for (SemesterGpa sg : previousSemesters) {
            if (sg.getSemesterNumber() < semesterNumber && "COMPLETED".equals(sg.getStatus())) {
                totalPrevCredits += sg.getTotalCreditsAttempted();
                totalPrevGradePoints = totalPrevGradePoints.add(
                        sg.getSemesterGpa().multiply(BigDecimal.valueOf(sg.getTotalCreditsAttempted())));
            }
        }
        if (totalPrevCredits > 0) {
            cumulativeBefore = totalPrevGradePoints.divide(BigDecimal.valueOf(totalPrevCredits), 2, RoundingMode.HALF_UP);
        }

        // Cumulative after = (prev grade points + current grade points) / (prev credits + current credits)
        BigDecimal cumulativeAfter;
        int totalAllCredits = totalPrevCredits + totalCreditsAttempted;
        if (totalAllCredits > 0) {
            cumulativeAfter = totalPrevGradePoints.add(weightedGradePoints)
                    .divide(BigDecimal.valueOf(totalAllCredits), 2, RoundingMode.HALF_UP);
        } else {
            cumulativeAfter = semesterGpa;
        }

        SemesterGpa gpa = SemesterGpa.builder()
                .studentId(studentId)
                .semesterNumber(semesterNumber)
                .semesterGpa(semesterGpa)
                .cumulativeGpaBefore(cumulativeBefore)
                .cumulativeGpaAfter(cumulativeAfter)
                .totalCreditsAttempted(totalCreditsAttempted)
                .totalCreditsEarned(totalCreditsEarned)
                .status("COMPLETED")
                .build();

        SemesterGpa saved = semesterGpaRepository.save(gpa);

        // Update Student.gpa and completedCredits
        Student student = studentService.getStudentById(studentId);
        student.setGpa(cumulativeAfter.doubleValue());
        student.setCompletedCredits(totalCreditsEarned);
        studentService.updateStudent(student.getId(), student);

        return saved;
    }

    public Map<String, Object> getTranscript(UUID studentId) {
        Student student = studentService.getStudentById(studentId);
        List<SemesterGpa> semesterGpas = semesterGpaRepository.findByStudentIdOrderBySemesterNumber(studentId);
        List<CourseResult> allResults = courseResultRepository.findByStudentIdOrderBySemesterNumber(studentId);

        Map<Integer, List<Map<String, Object>>> semesterSubjects = new LinkedHashMap<>();
        for (CourseResult r : allResults) {
            Subject subject = academicsService.getSubjectById(r.getSubjectId());
            Map<String, Object> entry = new HashMap<>();
            entry.put("subjectCode", subject.getSubjectCode());
            entry.put("subjectName", subject.getSubjectName());
            entry.put("creditHours", r.getCreditHours());
            entry.put("totalMarks", r.getTotalMarks());
            entry.put("maxMarks", r.getMaxMarks());
            entry.put("percentage", r.getPercentage());
            entry.put("letterGrade", r.getLetterGrade());
            entry.put("gpaPoints", r.getGpaPoints());
            entry.put("status", r.getStatus());
            semesterSubjects.computeIfAbsent(r.getSemesterNumber(), k -> new ArrayList<>()).add(entry);
        }

        Map<Integer, SemesterGpa> semesterGpaMap = new LinkedHashMap<>();
        for (SemesterGpa sg : semesterGpas) {
            semesterGpaMap.put(sg.getSemesterNumber(), sg);
        }

        Map<String, Object> transcript = new LinkedHashMap<>();
        transcript.put("student", student);
        transcript.put("semesterGpas", semesterGpaMap);
        transcript.put("semesterSubjects", semesterSubjects);

        BigDecimal cumulativeGpa = semesterGpas.isEmpty() ? BigDecimal.ZERO
                : semesterGpas.get(semesterGpas.size() - 1).getCumulativeGpaAfter();
        transcript.put("cumulativeGpa", cumulativeGpa);
        transcript.put("totalCreditsEarned",
                allResults.stream().filter(r -> "PASSED".equals(r.getStatus())).mapToInt(CourseResult::getCreditHours).sum());
        transcript.put("totalCreditsAttempted",
                allResults.stream().mapToInt(CourseResult::getCreditHours).sum());

        return transcript;
    }
}
