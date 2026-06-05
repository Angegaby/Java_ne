package NE.JAVA.dto.response;

import NE.JAVA.enums.BillStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class BillResponse {
    private Long id;
    private String billReference;
    private Long customerId;
    private String customerName;
    private Long meterId;
    private String meterNumber;
    private Long meterReadingId;
    private Integer billingMonth;
    private Integer billingYear;
    private BigDecimal consumption;
    private BigDecimal amountBeforeTax;
    private BigDecimal taxAmount;
    private BigDecimal fixedCharge;
    private BigDecimal penaltyAmount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal outstandingBalance;
    private LocalDate dueDate;
    private BillStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime approvedAt;
}
