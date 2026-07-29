package com.futuretech.lecturer.api.controller;

import com.futuretech.shared.api.ApiResponse;
import com.futuretech.lecturer.application.LecturerService;
import com.futuretech.lecturer.domain.Lecturer;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lecturer.api.dto.LecturerRegisterRequest;
import com.futuretech.lecturer.api.dto.CourseAssignRequest;
import com.futuretech.lecturer.api.dto.LecturerDTO;
import com.futuretech.lecturer.api.dto.CourseAssignmentDTO;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.infrastructure.persistence.SubjectRepository;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/lecturers")
public class AdminLecturerRestController {

    private static final Logger log = LoggerFactory.getLogger(AdminLecturerRestController.class);
    private final LecturerService lecturerService;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final SubjectRepository subjectRepository;

    public AdminLecturerRestController(LecturerService lecturerService,
                              CourseAssignmentRepository courseAssignmentRepository,
                              SubjectRepository subjectRepository) {
        this.lecturerService = lecturerService;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.subjectRepository = subjectRepository;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('admin:write')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAllLecturers() {
        List<Lecturer> lecturers = lecturerService.getAllLecturers();
        List<Map<String, Object>> responseList = new ArrayList<>();

        for (Lecturer lecturer : lecturers) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", lecturer.getId());
            map.put("userId", lecturer.getUserId());
            map.put("name", lecturer.getName());
            map.put("email", lecturer.getEmail());
            map.put("department", lecturer.getDepartment());
            map.put("designation", lecturer.getDesignation());
            map.put("phone", lecturer.getPhone());
            map.put("active", lecturer.isActive());
            map.put("createdAt", lecturer.getCreatedAt());

            // Fetch course assignments for this lecturer
            List<CourseAssignment> assignments = courseAssignmentRepository.findByLecturerIdAndActiveTrue(lecturer.getId());
            List<Map<String, Object>> assignmentMaps = assignments.stream().map(a -> {
                Map<String, Object> assignmentMap = new HashMap<>();
                assignmentMap.put("id", a.getId());
                assignmentMap.put("subjectId", a.getSubjectId());
                assignmentMap.put("semesterCode", a.getSemesterCode());
                assignmentMap.put("active", a.isActive());

                // Fetch subject details if possible
                try {
                    Optional<Subject> subjectOpt = subjectRepository.findById(a.getSubjectId());
                    if (subjectOpt.isPresent()) {
                        assignmentMap.put("subjectName", subjectOpt.get().getSubjectName());
                        assignmentMap.put("subjectCode", subjectOpt.get().getSubjectCode());
                    }
                } catch (Exception e) {
                    log.warn("Subject not found for assignment, showing without name: {}", e.getMessage());
                }
                return assignmentMap;
            }).collect(Collectors.toList());

            map.put("assignments", assignmentMaps);
            responseList.add(map);
        }

        return ResponseEntity.ok(ApiResponse.success("Lecturers retrieved successfully", responseList));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('admin:write')")
    public ResponseEntity<ApiResponse<LecturerDTO>> registerLecturer(@Valid @RequestBody LecturerRegisterRequest request) {
        Lecturer lecturer = lecturerService.registerLecturer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Lecturer registered successfully", LecturerDTO.from(lecturer)));
    }

    @PostMapping("/{lecturerId}/assign")
    @PreAuthorize("hasAuthority('admin:write')")
    public ResponseEntity<ApiResponse<CourseAssignmentDTO>> assignCourse(
            @PathVariable UUID lecturerId,
            @Valid @RequestBody CourseAssignRequest request) {

        Lecturer lecturer = lecturerService.getLecturerById(lecturerId);

        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new IllegalArgumentException("Subject not found with ID: " + request.subjectId()));

        Optional<CourseAssignment> existing = courseAssignmentRepository
                .findByLecturerIdAndSubjectIdAndSemesterCode(lecturerId, request.subjectId(), request.semesterCode());

        if (existing.isPresent()) {
            CourseAssignment ca = existing.get();
            if (!ca.isActive()) {
                ca.setActive(true);
                CourseAssignment saved = courseAssignmentRepository.save(ca);
                return ResponseEntity.ok(ApiResponse.success("Course assignment reactivated successfully",
                        toAssignmentDTO(saved, lecturer, subject)));
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("This course is already assigned to the lecturer for the specified semester."));
        }

        CourseAssignment ca = CourseAssignment.builder()
                .lecturer(lecturer)
                .subjectId(request.subjectId())
                .semesterCode(request.semesterCode())
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        CourseAssignment saved = courseAssignmentRepository.save(ca);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Course assigned successfully",
                        toAssignmentDTO(saved, lecturer, subject)));
    }

    private CourseAssignmentDTO toAssignmentDTO(CourseAssignment ca, Lecturer lecturer, Subject subject) {
        return CourseAssignmentDTO.from(ca, lecturer.getName(), subject.getSubjectCode(), subject.getSubjectName());
    }

    @DeleteMapping("/{lecturerId}/assignments/{assignmentId}")
    @PreAuthorize("hasAuthority('admin:write')")
    public ResponseEntity<ApiResponse<Void>> removeAssignment(
            @PathVariable UUID lecturerId,
            @PathVariable UUID assignmentId) {

        CourseAssignment ca = courseAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Assignment not found with ID: " + assignmentId));

        if (!ca.getLecturer().getId().equals(lecturerId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Assignment does not belong to this lecturer."));
        }

        ca.setActive(false);
        courseAssignmentRepository.save(ca);

        return ResponseEntity.ok(ApiResponse.success("Course assignment removed successfully.", null));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('admin:write')")
    public ResponseEntity<ApiResponse<Void>> deleteLecturer(@PathVariable UUID id) {
        lecturerService.deleteLecturer(id);
        return ResponseEntity.ok(ApiResponse.success("Lecturer permanently deleted.", null));
    }
}
