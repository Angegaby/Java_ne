package NE.JAVA.dto.response;

import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.TariffType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class TariffResponse {
    private Long id;
    private MeterType meterType;
    private TariffType tariffType;
    private BigDecimal pricePerUnit;
    private BigDecimal minConsumption;
    private BigDecimal maxConsumption;
    private BigDecimal fixedCharge;
    private BigDecimal vatPercentage;
    private BigDecimal penaltyPercentage;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private Integer version;
    private RecordStatus status;
    private LocalDateTime createdAt;
}
