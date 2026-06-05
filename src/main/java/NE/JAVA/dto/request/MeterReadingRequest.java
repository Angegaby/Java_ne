package NE.JAVA.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class MeterReadingRequest {

    @NotNull
    private Long meterId;

    @NotNull
    @Positive
    private BigDecimal previousReading;

    @NotNull
    @Positive
    private BigDecimal currentReading;

    @NotNull
    @PastOrPresent(message = "Reading date cannot be in the future")
    private LocalDate readingDate;

    @NotNull
    @Min(1) @Max(12)
    private Integer billingMonth;

    @NotNull
    @Min(2000)
    private Integer billingYear;
}
