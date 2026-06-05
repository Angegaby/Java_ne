package NE.JAVA.dto.request;

import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.TariffType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class TariffRequest {

    @NotNull(message = "Meter type is required. Use WATER or ELECTRICITY")
    private MeterType meterType;

    @NotNull(message = "Tariff type is required. Use FLAT or TIERED")
    private TariffType tariffType;

    @NotNull(message = "Price per unit is required")
    @Positive(message = "Price per unit must be greater than zero")
    private BigDecimal pricePerUnit;

    @PositiveOrZero(message = "Minimum consumption cannot be negative")
    private BigDecimal minConsumption;

    @PositiveOrZero(message = "Maximum consumption cannot be negative")
    private BigDecimal maxConsumption;

    @NotNull(message = "Service charge is required")
    @PositiveOrZero(message = "Service charge cannot be negative")
    private BigDecimal fixedCharge;

    @NotNull(message = "VAT percentage is required")
    @DecimalMin(value = "0.0", message = "VAT cannot be less than 0%")
    @DecimalMax(value = "100.0", message = "VAT cannot exceed 100%")
    private BigDecimal vatPercentage;

    @NotNull(message = "Late penalty percentage is required")
    @PositiveOrZero(message = "Late penalty cannot be negative")
    private BigDecimal penaltyPercentage;

    @NotNull(message = "Effective from date is required")
    private LocalDate effectiveFrom;

    private LocalDate effectiveTo;

    @NotNull(message = "Status is required. Use ACTIVE or INACTIVE")
    private RecordStatus status;
}
