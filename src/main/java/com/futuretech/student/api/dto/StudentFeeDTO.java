package com.futuretech.student.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentFeeDTO {

    private UUID studentId;
    private String studentName;
    private String studentRollNumber;
    private String programName;
    private String semester;
    private String dueDate;
    private BigDecimal totalFee;
    private BigDecimal paidAmount;
    private BigDecimal pendingAmount;
    private BigDecimal tuitionFee;
    private BigDecimal calculatedTotal;
}
