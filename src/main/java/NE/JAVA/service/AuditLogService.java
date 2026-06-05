package NE.JAVA.service;

import NE.JAVA.entity.AuditLog;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void log(User user, AuditAction action, String description, String ipAddress) {
        log(user, action, description, null, null, ipAddress);
    }

    @Transactional
    public void log(User user, AuditAction action, String description) {
        log(user, action, description, null, null, null);
    }

    @Transactional
    public void log(User user, AuditAction action, String description, String oldValue, String newValue) {
        log(user, action, description, oldValue, newValue, null);
    }

    @Transactional
    public void log(User user, AuditAction action, String description, String oldValue, String newValue, String ipAddress) {
        AuditLog auditLog = AuditLog.builder()
                .user(user)
                .action(action)
                .description(description)
                .oldValue(oldValue)
                .newValue(newValue)
                .timestamp(LocalDateTime.now())
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(auditLog);
    }
}
