package com.futuretech.notification.application.mapper;

import com.futuretech.notification.api.dto.NotificationDTO;
import com.futuretech.notification.api.dto.NotificationPreferenceDTO;
import com.futuretech.notification.domain.Notification;
import com.futuretech.notification.domain.NotificationPreference;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.student.application.StudentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NotificationMapper {

    private static final Logger log = LoggerFactory.getLogger(NotificationMapper.class);

    private NotificationMapper() {}

    public static NotificationDTO toDTO(Notification n, StudentService studentService,
                                         AcademicsService academicsService, FinanceService financeService) {
        String relatedEntityName = null;
        if (n.getRelatedEntityId() != null) {
            try {
                String type = n.getRelatedEntityType();
                if ("ENROLLMENT".equals(type)) {
                    var enrollment = academicsService.getEnrollmentById(n.getRelatedEntityId());
                    var student = studentService.getStudentById(enrollment.getStudentId());
                    relatedEntityName = student.getName();
                } else if ("INVOICE".equals(type)) {
                    var invoice = financeService.getInvoiceById(n.getRelatedEntityId());
                    var student = studentService.getStudentById(invoice.getStudentId());
                    relatedEntityName = student.getName();
                }
            } catch (Exception e) {
                log.debug("Failed to resolve related entity name for notification {}: {}", n.getId(), e.getMessage());
            }
        }
        return new NotificationDTO(
            n.getId(), n.getUserId(), n.getTitle(), n.getMessage(),
            n.getType(), n.getStatus(), n.getLink(),
            n.getRelatedEntityType(), n.getRelatedEntityId(), relatedEntityName,
            n.getCreatedAt(), n.getReadAt()
        );
    }

    public static NotificationPreferenceDTO toPrefDTO(NotificationPreference p) {
        return new NotificationPreferenceDTO(p.isEmailEnabled(), p.isSmsEnabled(), p.isInAppEnabled());
    }
}
