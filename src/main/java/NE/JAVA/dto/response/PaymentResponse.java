package NE.JAVA.dto.response;

import NE.JAVA.enums.BillStatus;
import NE.JAVA.enums.PaymentMethod;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long billId;
    private String billReference;
    private BigDecimal amountPaid;
    private PaymentMethod paymentMethod;
    private LocalDate paymentDate;
    private String referenceNumber;
    private LocalDateTime createdAt;
    /** Updated bill status after this payment (PAID or PARTIALLY_PAID). */
    private BillStatus billStatus;
    private BigDecimal billOutstandingBalance;
}
