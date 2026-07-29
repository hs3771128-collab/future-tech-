package com.futuretech.support.domain.entity;

import com.futuretech.shared.infrastructure.persistence.LenientUuidConverter;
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
@Table(name = "support_ticket_attachments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketAttachment {

    @Id
    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID ticketId;

    private String fileName;

    private String storedName;

    private String filePath;

    private long fileSize;

    private String contentType;

    @Convert(converter = LenientUuidConverter.class)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID uploadedBy;

    private boolean isRemoved;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
