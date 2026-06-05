package NE.JAVA.dto.request;

import NE.JAVA.enums.MeterStatus;
import NE.JAVA.enums.MeterType;
import NE.JAVA.validation.ValidMeterNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Data;

import java.time.LocalDate;

@Data
public class MeterRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotBlank(message = "Meter number cannot be empty")
    @ValidMeterNumber
    private String meterNumber;

    @NotNull(message = "Meter type is required. Use WATER or ELECTRICITY")
    private MeterType meterType;

    @NotNull(message = "Installation date is required")
    @PastOrPresent(message = "Installation date cannot be in the future")
    private LocalDate installationDate;

    @NotNull(message = "Meter status is required. Use ACTIVE, INACTIVE, or DISCONNECTED")
    private MeterStatus status;
}
