package NE.JAVA.repository;

import NE.JAVA.entity.Payment;
import NE.JAVA.enums.PaymentMethod;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByReferenceNumber(String referenceNumber);
    Optional<Payment> findByReferenceNumber(String referenceNumber);

    @Query("""
            SELECT p FROM Payment p
            WHERE (COALESCE(:keyword, '') = '' OR p.referenceNumber LIKE CONCAT('%', :keyword, '%')
                OR p.bill.billReference LIKE CONCAT('%', :keyword, '%'))
            AND (:method IS NULL OR p.paymentMethod = :method)
            AND (:billId IS NULL OR p.bill.id = :billId)
            AND (:customerId IS NULL OR p.bill.customer.id = :customerId)
            AND p.paymentDate >= COALESCE(:from, p.paymentDate)
            AND p.paymentDate <= COALESCE(:to, p.paymentDate)
            AND p.createdAt >= COALESCE(:createdFrom, p.createdAt)
            AND p.createdAt <= COALESCE(:createdTo, p.createdAt)
            """)
    Page<Payment> searchPayments(@Param("keyword") String keyword,
                                 @Param("method") PaymentMethod method,
                                 @Param("billId") Long billId,
                                 @Param("customerId") Long customerId,
                                 @Param("from") LocalDate from,
                                 @Param("to") LocalDate to,
                                 @Param("createdFrom") LocalDateTime createdFrom,
                                 @Param("createdTo") LocalDateTime createdTo,
                                 Pageable pageable);
}
