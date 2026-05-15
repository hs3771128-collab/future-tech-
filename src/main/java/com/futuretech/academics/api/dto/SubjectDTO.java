package com.futuretech.academics.api.dto;

import java.util.UUID;

public record SubjectDTO(
    UUID id,
    UUID programId,
    String programCode,
    String programName,
    String subjectCode,
    String subjectName,
    Integer creditHours,
    Integer semesterNumber,
    boolean active
) {}
