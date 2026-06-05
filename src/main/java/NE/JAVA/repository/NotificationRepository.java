package NE.JAVA.repository;

import NE.JAVA.entity.Notification;
import NE.JAVA.enums.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByBillId(Long billId);

    boolean existsByBillIdAndMessageContainingIgnoreCase(Long billId, String fragment);

    Optional<Notification> findTopByBillIdAndStatusOrderByCreatedAtDesc(Long billId, NotificationStatus status);

    Optional<Notification> findTopByBillIdOrderByCreatedAtDesc(Long billId);

    @Query("""
            SELECT n FROM Notification n
            WHERE (:customerId IS NULL OR n.customer.id = :customerId)
            AND (:status IS NULL OR n.status = :status)
            """)
    Page<Notification> searchNotifications(@Param("customerId") Long customerId,
                                           @Param("status") NotificationStatus status,
                                           Pageable pageable);
}
