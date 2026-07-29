package com.futuretech.support.application.mapper;

import com.futuretech.support.api.dto.TicketCommentDTO;
import com.futuretech.support.api.dto.TicketDTO;
import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.domain.entity.TicketComment;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketDTO toDTO(Ticket ticket, String reportedByName, String assignedToName,
                           int commentCount, int attachmentCount) {
        return new TicketDTO(
            ticket.getId(),
            ticket.getReportedBy(),
            reportedByName,
            ticket.getStudentId(),
            null,
            ticket.getSubject(),
            ticket.getDescription(),
            ticket.getStatus(),
            ticket.getPriority(),
            ticket.getCategory(),
            ticket.getAssignedTo(),
            assignedToName,
            ticket.getAssignedBy(),
            ticket.getAssignedAt(),
            ticket.getClosedAt(),
            ticket.getReopenedCount(),
            ticket.getCreatedAt(),
            ticket.getUpdatedAt(),
            commentCount,
            attachmentCount,
            ticket.getDepartment(),
            ticket.getCampus(),
            ticket.getBuilding(),
            ticket.getRoom(),
            ticket.getDeviceType(),
            ticket.getReferenceNumber()
        );
    }

    public TicketCommentDTO toCommentDTO(TicketComment comment, String authorName) {
        return new TicketCommentDTO(
            comment.getId(),
            comment.getTicketId(),
            comment.getAuthorId(),
            authorName,
            comment.getMessage(),
            comment.isInternal(),
            comment.getCreatedAt()
        );
    }
}
