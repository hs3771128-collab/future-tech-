package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.Ticket;
import com.futuretech.support.domain.enums.TicketCategory;
import com.futuretech.support.domain.enums.TicketPriority;
import com.futuretech.support.domain.enums.TicketStatus;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TicketSpecification {

    public static Specification<Ticket> withFilters(String search, String status, String priority,
                                                     String category, UUID assignedTo, UUID reportedBy,
                                                     LocalDateTime dateFrom, LocalDateTime dateTo) {
        return (Root<Ticket> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("subject")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (status != null && !status.isBlank()) {
                try {
                    predicates.add(cb.equal(root.get("status"), TicketStatus.valueOf(status.toUpperCase())));
                } catch (IllegalArgumentException ignored) {}
            }

            if (priority != null && !priority.isBlank()) {
                try {
                    predicates.add(cb.equal(root.get("priority"), TicketPriority.valueOf(priority.toUpperCase())));
                } catch (IllegalArgumentException ignored) {}
            }

            if (category != null && !category.isBlank()) {
                try {
                    predicates.add(cb.equal(root.get("category"), TicketCategory.valueOf(category.toUpperCase())));
                } catch (IllegalArgumentException ignored) {}
            }

            if (assignedTo != null) {
                predicates.add(cb.equal(root.get("assignedTo"), assignedTo));
            }

            if (reportedBy != null) {
                predicates.add(cb.equal(root.get("reportedBy"), reportedBy));
            }

            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), dateFrom));
            }

            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), dateTo));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
