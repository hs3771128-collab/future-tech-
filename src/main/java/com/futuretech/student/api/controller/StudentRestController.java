package com.futuretech.student.api.controller;

import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.shared.api.ApiResponse;
import com.futuretech.student.api.dto.*;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/students")
public class StudentRestController {

    private final StudentService studentService;

    public StudentRestController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> createStudent(@Valid @RequestBody StudentCreateRequest request) {
        Student student = studentService.createStudent(mapToEntity(request));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Student created successfully", mapToDTO(student)));
    }

    private void checkOwnership(Student student) {
        if (!com.futuretech.shared.utils.SecurityUtils.hasAnyAuthority("student:write")) {
            String currentUserEmail = com.futuretech.shared.utils.SecurityUtils.getCurrentUsername();
            if (currentUserEmail == null || !currentUserEmail.equalsIgnoreCase(student.getEmail())) {
                throw new org.springframework.security.access.AccessDeniedException("Access Denied: You do not own this student profile.");
            }
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('student:read')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> getStudentById(@PathVariable UUID id) {
        Student student = studentService.getStudentById(id);
        checkOwnership(student);
        return ResponseEntity.ok(ApiResponse.success("Student retrieved successfully", mapToDTO(student)));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('student:read')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> getStudentByUserId(@PathVariable UUID userId) {
        java.util.Optional<Student> studentOpt = studentService.getStudentByUserId(userId);
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            checkOwnership(student);
            return ResponseEntity.ok(ApiResponse.success("Student retrieved successfully", mapToDTO(student)));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Student not found for user ID: " + userId));
        }
    }

    @GetMapping
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<List<StudentProfileDTO>>> getAllStudents() {
        List<Student> students = studentService.getAllStudents();
        List<StudentProfileDTO> studentDTOs = students.stream().map(this::mapToDTO).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success("Students retrieved successfully", studentDTOs));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('student:write') or hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> updateStudent(
             @PathVariable UUID id,
             @Valid @RequestBody StudentUpdateRequest request) {
        Student existingStudent = studentService.getStudentById(id);
        checkOwnership(existingStudent);
        Student studentDetails = new Student();
        studentDetails.setName(request.name());
        studentDetails.setEmail(request.email());
        // Convert Integer to BigDecimal for intermediateMarks
        if (request.intermediateMarks() != null) {
            studentDetails.setIntermediateMarks(BigDecimal.valueOf(request.intermediateMarks()));
        }
        studentDetails.setPriorQualification(request.priorQualification());
        studentDetails.setPriorInstitution(request.priorInstitution());
        studentDetails.setAge(request.age() != null ? request.age() : existingStudent.getAge());
        studentDetails.setDateOfBirth(request.dateOfBirth());
        studentDetails.setAdmissionType(AdmissionType.valueOf(request.admissionType()));
        studentDetails.setEntrySemester(request.entrySemester());
        studentDetails.setTransferCredits(request.transferCredits() != null ? request.transferCredits() : 0);
        studentDetails.setAdmittedProgramId(request.admittedProgramId());
        Student student = studentService.updateStudent(id, studentDetails);
        return ResponseEntity.ok(ApiResponse.success("Student updated successfully", mapToDTO(student)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<Void>> deleteStudent(@PathVariable UUID id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(ApiResponse.success("Student deleted successfully", null));
    }

    @PatchMapping("/{id}/gpa")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> updateGpa(
            @PathVariable UUID id,
            @Valid @RequestBody GpaUpdateRequest request) {
        BigDecimal gpaValue = request.gpa();
        Student student = studentService.updateGpa(id, gpaValue);
        return ResponseEntity.ok(ApiResponse.success("GPA updated successfully", mapToDTO(student)));
    }

    @PatchMapping("/{id}/credits")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> updateCompletedCredits(
            @PathVariable UUID id,
            @Valid @RequestBody CreditsUpdateRequest request) {
        Student student = studentService.updateCompletedCredits(id, request.credits());
        return ResponseEntity.ok(ApiResponse.success("Credits updated successfully", mapToDTO(student)));
    }

    @PatchMapping("/{id}/profile-complete")
    @PreAuthorize("hasAuthority('student:write') or hasAuthority('profile:write')")
    public ResponseEntity<ApiResponse<StudentProfileDTO>> markProfileCompleted(@PathVariable UUID id) {
        Student existingStudent = studentService.getStudentById(id);
        checkOwnership(existingStudent);
        Student student = studentService.markProfileCompleted(id);
        return ResponseEntity.ok(ApiResponse.success("Profile marked as completed", mapToDTO(student)));
    }

    private StudentProfileDTO mapToDTO(Student student) {
        // Convert BigDecimal to Double for DTO
        Double intermediateMarks = student.getIntermediateMarks() != null 
            ? student.getIntermediateMarks().doubleValue() 
            : null;
        
        return new StudentProfileDTO(
                student.getId(),
                student.getUserId(),
                student.getRollNumber(),
                student.getName(),
                student.getEmail(),
                intermediateMarks,
                student.getPriorQualification(),
                student.getPriorInstitution(),
                student.getAge(),
                student.getDateOfBirth(),
                student.getAdmissionType(),
                student.getEntrySemester(),
                student.getTransferCredits(),
                student.getAdmittedProgramId(),
                student.getGpa(),
                student.getCompletedCredits(),
                null,
                student.isProfileCompleted()
        );
    }

    private Student mapToEntity(StudentCreateRequest request) {
        // Convert Integer to BigDecimal for intermediateMarks
        BigDecimal intermediateMarks = request.intermediateMarks() != null 
            ? BigDecimal.valueOf(request.intermediateMarks()) 
            : null;
        
        return Student.builder()
            .userId(UUID.fromString(request.userId()))
            .name(request.name())
            .email(request.email())
            .intermediateMarks(intermediateMarks)
            .priorQualification(request.priorQualification())
            .age(request.age())
            .dateOfBirth(request.dateOfBirth())
            .admissionType(AdmissionType.valueOf(request.admissionType()))
            .entrySemester(request.entrySemester())
            .transferCredits(request.transferCredits())
            .admittedProgramId(request.admittedProgramId() != null && !request.admittedProgramId().isBlank() 
                ? UUID.fromString(request.admittedProgramId()) 
                : null)
            .build();
    }
}
