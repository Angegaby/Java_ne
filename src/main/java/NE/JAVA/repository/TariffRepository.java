package NE.JAVA.repository;

import NE.JAVA.entity.Tariff;
import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface TariffRepository extends JpaRepository<Tariff, Long> {

    @Query("""
            SELECT t FROM Tariff t
            WHERE t.meterType = :meterType
            AND t.status = :status
            AND t.effectiveFrom <= :billingDate
            AND (t.effectiveTo IS NULL OR t.effectiveTo >= :billingDate)
            ORDER BY t.version DESC, COALESCE(t.minConsumption, 0) ASC
            """)
    java.util.List<Tariff> findActiveTariffs(@Param("meterType") MeterType meterType,
                                             @Param("billingDate") LocalDate billingDate,
                                             @Param("status") RecordStatus status,
                                             Pageable pageable);

    @Query("""
            SELECT MAX(t.version) FROM Tariff t WHERE t.meterType = :meterType
            """)
    Integer findMaxVersionByMeterType(@Param("meterType") MeterType meterType);

    @Query("""
            SELECT t FROM Tariff t
            WHERE (:meterType IS NULL OR t.meterType = :meterType)
            AND (:status IS NULL OR t.status = :status)
            """)
    Page<Tariff> searchTariffs(@Param("meterType") MeterType meterType,
                               @Param("status") RecordStatus status,
                               Pageable pageable);
}
