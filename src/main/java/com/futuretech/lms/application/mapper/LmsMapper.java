package com.futuretech.lms.application.mapper;

import com.futuretech.lms.api.dto.*;
import com.futuretech.lms.domain.*;
import com.futuretech.student.domain.Student;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class LmsMapper {

    private LmsMapper() {}

    public static CourseSummaryResponse toCourseSummary(com.futuretech.academics.domain.Subject subject, String lecturerName) {
        return CourseSummaryResponse.from(subject, lecturerName);
    }

    public static LectureSummaryResponse toLectureSummary(Lecture lecture) {
        return LectureSummaryResponse.from(lecture);
    }

    public static AssignmentSummaryResponse toAssignmentSummary(Assignment assignment) {
        return AssignmentSummaryResponse.from(assignment);
    }

    public static QuizSummaryResponse toQuizSummary(Quiz quiz) {
        return QuizSummaryResponse.from(quiz);
    }

    public static ExamSummaryResponse toExamSummary(Exam exam) {
        return ExamSummaryResponse.from(exam);
    }

    public static QuizQuestionResponse toQuizQuestionResponse(QuizQuestion question) {
        return QuizQuestionResponse.from(question);
    }

    public static ExamQuestionResponse toExamQuestionResponse(ExamQuestion question) {
        return ExamQuestionResponse.from(question);
    }

    public static AssignmentSubmissionResponse toAssignmentSubmissionResponse(AssignmentSubmission submission) {
        return AssignmentSubmissionResponse.from(submission);
    }

    public static AttendanceSummaryResponse toAttendanceSummary(Map<String, Object> map) {
        return AttendanceSummaryResponse.from(map);
    }

    public static List<QuizStartResponse.BreakdownItem> toBreakdownItems(List<Map<String, Object>> breakdown) {
        return breakdown.stream()
                .map(m -> new QuizStartResponse.BreakdownItem(
                        (String) m.get("questionText"),
                        (String) m.get("selectedOption"),
                        (String) m.get("correctOption"),
                        m.get("marks") instanceof java.math.BigDecimal bd ? bd : null,
                        m.get("score") instanceof java.math.BigDecimal bd ? bd : null))
                .toList();
    }

    public static List<ExamStartResponse.BreakdownItem> toExamBreakdownItems(List<Map<String, Object>> breakdown) {
        return breakdown.stream()
                .map(m -> new ExamStartResponse.BreakdownItem(
                        (String) m.get("questionText"),
                        (String) m.get("questionType"),
                        (String) m.get("selectedOption"),
                        (String) m.get("correctOption"),
                        m.get("marks") instanceof java.math.BigDecimal bd ? bd : null,
                        m.get("score") instanceof java.math.BigDecimal bd ? bd : null))
                .toList();
    }
}
