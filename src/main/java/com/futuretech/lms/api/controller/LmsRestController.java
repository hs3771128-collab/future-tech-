package com.futuretech.lms.api.controller;

import com.futuretech.lms.application.LmsService;
import com.futuretech.lms.domain.Exam;
import com.futuretech.lms.domain.ExamQuestion;
import com.futuretech.lms.infrastructure.persistence.ExamQuestionRepository;
import com.futuretech.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/exams")
public class LmsRestController {

    private final LmsService lmsService;
    private final ExamQuestionRepository examQuestionRepository;

    public LmsRestController(LmsService lmsService,
                             ExamQuestionRepository examQuestionRepository) {
        this.lmsService = lmsService;
        this.examQuestionRepository = examQuestionRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<List<Exam>>> getExamsByCourse(@RequestParam UUID courseAssignmentId) {
        List<Exam> exams = lmsService.getExamsByCourseAssignment(courseAssignmentId);
        return ResponseEntity.ok(ApiResponse.success("Exams retrieved", exams));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<Exam>> getExam(@PathVariable UUID id) {
        Exam exam = lmsService.getExamById(id);
        return ResponseEntity.ok(ApiResponse.success("Exam retrieved", exam));
    }

    @GetMapping("/{id}/questions")
    @PreAuthorize("hasAuthority('notification:read')")
    public ResponseEntity<ApiResponse<List<ExamQuestion>>> getExamQuestions(@PathVariable UUID id) {
        List<ExamQuestion> questions = examQuestionRepository.findByExamId(id);
        return ResponseEntity.ok(ApiResponse.success("Questions retrieved", questions));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('lecturer:write')")
    public ResponseEntity<ApiResponse<Exam>> createExam(@RequestParam UUID courseAssignmentId,
                                                         @RequestParam String examType,
                                                         @RequestParam String title,
                                                         @RequestParam(required = false) String description,
                                                         @RequestParam int timeLimitMinutes,
                                                         @RequestParam BigDecimal maxMarks,
                                                         @RequestParam(required = false) String examDateStr,
                                                         @RequestParam(required = false) String startTimeStr,
                                                         @RequestParam(required = false) String location) {
        LocalDate examDate = examDateStr != null && !examDateStr.isBlank() ? LocalDate.parse(examDateStr) : null;
        LocalTime startTime = startTimeStr != null && !startTimeStr.isBlank() ? LocalTime.parse(startTimeStr) : null;
        Exam exam = lmsService.createExam(courseAssignmentId, examType, title, description,
                timeLimitMinutes, maxMarks, examDate, startTime, location);
        return ResponseEntity.ok(ApiResponse.success("Exam created", exam));
    }

    @PostMapping("/{id}/questions")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public ResponseEntity<ApiResponse<ExamQuestion>> addQuestion(@PathVariable UUID id,
                                                                  @RequestParam String questionText,
                                                                  @RequestParam String questionType,
                                                                  @RequestParam(required = false) String optionA,
                                                                  @RequestParam(required = false) String optionB,
                                                                  @RequestParam(required = false) String optionC,
                                                                  @RequestParam(required = false) String optionD,
                                                                  @RequestParam(required = false) String correctOption,
                                                                  @RequestParam BigDecimal marks) {
        ExamQuestion question = lmsService.addQuestionToExam(id, questionText, questionType,
                optionA, optionB, optionC, optionD, correctOption, marks);
        return ResponseEntity.ok(ApiResponse.success("Question added", question));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('lecturer:write')")
    public ResponseEntity<ApiResponse<Exam>> activateExam(@PathVariable UUID id) {
        Exam exam = lmsService.activateExam(id);
        return ResponseEntity.ok(ApiResponse.success("Exam activated", exam));
    }
}
