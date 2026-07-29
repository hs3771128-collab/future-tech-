package com.futuretech.canteen.infrastructure.persistence;

import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminProcedureRepository {

    @Procedure("SP_CLEANUP_EXPIRED_TOKENS")
    void cleanupExpiredTokens(
        @Param("p_deleted_password_tokens") Integer[] deletedPasswordTokens,
        @Param("p_deleted_email_tokens") Integer[] deletedEmailTokens,
        @Param("p_success") Integer[] success,
        @Param("p_message") String[] message
    );

    @Procedure("SP_UNLOCK_EXPIRED_LOCKOUTS")
    void unlockExpiredLockouts(
        @Param("p_unlocked_count") Integer[] unlockedCount,
        @Param("p_success") Integer[] success,
        @Param("p_message") String[] message
    );

    @Procedure("SP_ARCHIVE_OLD_NOTIFICATIONS")
    void archiveOldNotifications(
        @Param("p_days_old") Integer daysOld,
        @Param("p_archived_count") Integer[] archivedCount,
        @Param("p_success") Integer[] success,
        @Param("p_message") String[] message
    );
}
