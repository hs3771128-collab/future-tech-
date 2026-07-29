package com.futuretech.support.domain.entity;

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
@Table(name = "ticket_forwardings")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketForwarding {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "ticket_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID ticketId;

    @Column(name = "forwarded_by", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID forwardedBy;

    @Column(name = "forwarded_to_department", nullable = false, length = 50)
    private String forwardedToDepartment;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 500)
    private String reason;

    @Column(name = "resolved_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (status == null) status = "PENDING";
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
