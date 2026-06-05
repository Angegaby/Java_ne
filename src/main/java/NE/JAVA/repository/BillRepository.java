package NE.JAVA.repository;

import NE.JAVA.entity.Bill;
import NE.JAVA.enums.BillStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    boolean existsByCustomerId(Long customerId);
    boolean existsByMeterIdAndBillingMonthAndBillingYear(Long meterId, Integer billingMonth, Integer billingYear);
    Optional<Bill> findByBillReference(String billReference);

    @Query("""
            SELECT b FROM Bill b
            WHERE (COALESCE(:keyword, '') = '' OR b.billReference LIKE CONCAT('%', :keyword, '%')
                OR LOWER(b.customer.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:status IS NULL OR b.status = :status)
            AND (:customerId IS NULL OR b.customer.id = :customerId)
            AND (:month IS NULL OR b.billingMonth = :month)
            AND (:year IS NULL OR b.billingYear = :year)
            AND b.createdAt >= COALESCE(:from, b.createdAt)
            AND b.createdAt <= COALESCE(:to, b.createdAt)
            """)
    Page<Bill> searchBills(@Param("keyword") String keyword,
                           @Param("status") BillStatus status,
                           @Param("customerId") Long customerId,
                           @Param("month") Integer month,
                           @Param("year") Integer year,
                           @Param("from") LocalDateTime from,
                           @Param("to") LocalDateTime to,
                           Pageable pageable);
}
