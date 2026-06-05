package NE.JAVA.repository;

import NE.JAVA.entity.AuditLog;
import NE.JAVA.enums.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:action IS NULL OR a.action = :action)
            AND (:userId IS NULL OR a.user.id = :userId)
            AND a.timestamp >= COALESCE(:from, a.timestamp)
            AND a.timestamp <= COALESCE(:to, a.timestamp)
            """)
    Page<AuditLog> searchAuditLogs(@Param("action") AuditAction action,
                                   @Param("userId") Long userId,
                                   @Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to,
                                   Pageable pageable);
}
