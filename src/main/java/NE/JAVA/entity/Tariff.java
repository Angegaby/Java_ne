package NE.JAVA.entity;

import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.TariffType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tariffs")
public class Tariff extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeterType meterType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TariffType tariffType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerUnit;

    @Column(precision = 12, scale = 2)
    private BigDecimal minConsumption;

    @Column(precision = 12, scale = 2)
    private BigDecimal maxConsumption;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal fixedCharge;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal vatPercentage;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal penaltyPercentage;

    @Column(nullable = false)
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @Column(nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordStatus status;
}
