package NE.JAVA.dto.response;

import NE.JAVA.enums.MeterStatus;
import NE.JAVA.enums.MeterType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class MeterResponse {
    private Long id;
    private Long customerId;
    private String customerName;
    private String meterNumber;
    private MeterType meterType;
    private LocalDate installationDate;
    private MeterStatus status;
    private LocalDateTime createdAt;
}
