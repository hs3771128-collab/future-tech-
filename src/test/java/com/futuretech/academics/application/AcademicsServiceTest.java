package com.futuretech.academics.application;

import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import com.futuretech.academics.infrastructure.persistence.AcademicProgramRepository;
import com.futuretech.academics.infrastructure.persistence.EnrollmentRepository;
import com.futuretech.academics.infrastructure.persistence.SubjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicsServiceTest {

    @Mock private AcademicProgramRepository programRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private EnrollmentRepository enrollmentRepository;

    private AcademicsService academicsService;

    @BeforeEach
    void setUp() {
        academicsService = new AcademicsService(programRepository, subjectRepository, enrollmentRepository, null);
    }

    @Test
    @DisplayName("selectSubjects should enforce program creditsPerSemester range")
    void selectSubjects_shouldEnforceProgramCreditRange() {
        UUID enrollmentId = UUID.randomUUID();
        UUID programId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();

        AcademicProgram program = AcademicProgram.builder()
                .id(programId)
                .programCode("CS")
                .programName("Computer Science")
                .totalCredits(130)
                .creditsPerSemester(15)
                .programFee(BigDecimal.valueOf(50000))
                .durationYears(4)
                .build();

        Enrollment enrollment = Enrollment.builder()
                .id(enrollmentId)
                .programId(programId)
                .status(EnrollmentStatus.INITIATED)
                .build();

        Subject subject = Subject.builder()
                .id(subjectId)
                .programId(programId)
                .creditHours(3)
                .subjectCode("CS101")
                .subjectName("Intro to CS")
                .semesterNumber(1)
                .build();

        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(enrollment));
        when(programRepository.findById(programId)).thenReturn(Optional.of(program));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));
        when(subjectRepository.findAllById(any())).thenReturn(java.util.List.of(subject));
        when(enrollmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThrows(IllegalArgumentException.class,
                () -> academicsService.selectSubjects(enrollmentId, Set.of(subjectId)),
                "3 credits should fail 15-credit validation");
    }

    @Test
    @DisplayName("selectSubjects should accept credits in program range")
    void selectSubjects_shouldAcceptValidCreditRange() {
        UUID enrollmentId = UUID.randomUUID();
        UUID programId = UUID.randomUUID();
        UUID subject1 = UUID.randomUUID();
        UUID subject2 = UUID.randomUUID();
        UUID subject3 = UUID.randomUUID();
        UUID subject4 = UUID.randomUUID();
        UUID subject5 = UUID.randomUUID();

        AcademicProgram program = AcademicProgram.builder()
                .id(programId)
                .programCode("CS")
                .creditsPerSemester(15)
                .totalCredits(130)
                .programFee(BigDecimal.valueOf(50000))
                .durationYears(4)
                .build();

        Enrollment enrollment = Enrollment.builder()
                .id(enrollmentId)
                .programId(programId)
                .status(EnrollmentStatus.INITIATED)
                .build();

        when(enrollmentRepository.findById(enrollmentId)).thenReturn(Optional.of(enrollment));
        when(programRepository.findById(programId)).thenReturn(Optional.of(program));
        when(enrollmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Set<UUID> subjectIds = Set.of(subject1, subject2, subject3, subject4, subject5);
        for (UUID id : subjectIds) {
            Subject s = Subject.builder()
                    .id(id).programId(programId).creditHours(3)
                    .subjectCode("CS" + id.toString().substring(0, 4))
                    .subjectName("Subject " + id)
                    .semesterNumber(1)
                    .build();
            when(subjectRepository.findById(id)).thenReturn(Optional.of(s));
        }
        when(subjectRepository.findAllById(any())).thenAnswer(i ->
                ((Set<UUID>) i.getArgument(0)).stream()
                        .map(id -> Subject.builder()
                                .id(id).programId(programId).creditHours(3)
                                .subjectCode("CS" + id.toString().substring(0, 4))
                                .subjectName("Subject " + id)
                                .semesterNumber(1)
                                .build())
                        .toList()
        );

        Enrollment result = academicsService.selectSubjects(enrollmentId, subjectIds);
        assertEquals(EnrollmentStatus.SUBJECTS_CONFIRMED, result.getStatus());
    }
}