package NE.JAVA.repository;

import NE.JAVA.entity.MeterReading;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    boolean existsByMeterIdAndBillingMonthAndBillingYear(Long meterId, Integer billingMonth, Integer billingYear);
    Optional<MeterReading> findByMeterIdAndBillingMonthAndBillingYear(Long meterId, Integer billingMonth, Integer billingYear);

    @Query("""
            SELECT mr FROM MeterReading mr
            WHERE (:meterId IS NULL OR mr.meter.id = :meterId)
            AND (:month IS NULL OR mr.billingMonth = :month)
            AND (:year IS NULL OR mr.billingYear = :year)
            AND mr.createdAt >= COALESCE(:from, mr.createdAt)
            AND mr.createdAt <= COALESCE(:to, mr.createdAt)
            """)
    Page<MeterReading> searchReadings(@Param("meterId") Long meterId,
                                      @Param("month") Integer month,
                                      @Param("year") Integer year,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to,
                                      Pageable pageable);
}
