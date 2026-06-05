package NE.JAVA.repository;

import NE.JAVA.entity.Meter;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.enums.MeterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MeterRepository extends JpaRepository<Meter, Long> {
    boolean existsByCustomerId(Long customerId);
    boolean existsByMeterNumber(String meterNumber);
    boolean existsByMeterNumberAndIdNot(String meterNumber, Long id);
    Optional<Meter> findByMeterNumber(String meterNumber);

    @Query("""
            SELECT m FROM Meter m
            WHERE (COALESCE(:keyword, '') = '' OR m.meterNumber LIKE CONCAT('%', :keyword, '%')
                OR LOWER(m.customer.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            AND (:status IS NULL OR m.status = :status)
            AND (:meterType IS NULL OR m.meterType = :meterType)
            AND (:customerId IS NULL OR m.customer.id = :customerId)
            AND m.createdAt >= COALESCE(:from, m.createdAt)
            AND m.createdAt <= COALESCE(:to, m.createdAt)
            """)
    Page<Meter> searchMeters(@Param("keyword") String keyword,
                             @Param("status") MeterStatus status,
                             @Param("meterType") MeterType meterType,
                             @Param("customerId") Long customerId,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to,
                             Pageable pageable);
}
