package com.futuretech.support.domain.entity;

import com.futuretech.support.domain.enums.TicketStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tickets")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "reported_by", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID reportedBy;

    @Column(name = "student_id")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;

    @Column(nullable = false)
    private String subject;

    @Lob
    private String description;

    @Column(nullable = false)
    private String status = "OPEN";

    @Column(nullable = false)
    private String priority;

    @Column(nullable = false)
    private String category;

    @Column(name = "assigned_to")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID assignedTo;

    @Column(name = "assigned_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID assignedBy;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "reopened_count")
    private int reopenedCount;

    @Column(name = "department")
    private String department;

    @Column
    private String campus;

    @Column
    private String building;

    @Column
    private String room;

    @Column(name = "device_type")
    private String deviceType;

    @Column(name = "reference_number")
    private String referenceNumber;

    @Column(nullable = false)
    private String source;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "OPEN";
        }
    }

    public void assignTo(UUID assigneeId, UUID assignedByUserId) {
        this.assignedTo = assigneeId;
        this.assignedBy = assignedByUserId;
        this.assignedAt = LocalDateTime.now();
        this.status = "ASSIGNED";
    }

    public void startProgress() {
        this.status = "IN_PROGRESS";
    }

    public void waitForStudent() {
        this.status = "WAITING_FOR_STUDENT";
    }

    public void resolve() {
        this.status = "CLOSED";
        this.closedAt = LocalDateTime.now();
    }

    public void reopen() {
        this.reopenedCount++;
        this.status = "REOPENED";
    }
}