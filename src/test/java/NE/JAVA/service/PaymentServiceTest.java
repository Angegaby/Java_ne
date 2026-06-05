package NE.JAVA.service;

import NE.JAVA.dto.request.PaymentRequest;
import NE.JAVA.entity.Bill;
import NE.JAVA.entity.Customer;
import NE.JAVA.enums.BillStatus;
import NE.JAVA.enums.PaymentMethod;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.NotificationRepository;
import NE.JAVA.repository.PaymentRepository;
import NE.JAVA.security.CustomUserDetails;
import NE.JAVA.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BillRepository billRepository;
    @Mock private BillService billService;
    @Mock private CustomerRepository customerRepository;
    @Mock private NotificationRepository notificationRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    @InjectMocks private PaymentService paymentService;

    private Bill bill;

    @BeforeEach
    void setUp() {
        Customer customer = Customer.builder().id(1L).fullName("Jane").email("jane@test.rw").build();
        bill = Bill.builder()
                .id(1L).billReference("BILL-001").customer(customer)
                .totalAmount(BigDecimal.valueOf(1000))
                .paidAmount(BigDecimal.ZERO)
                .outstandingBalance(BigDecimal.valueOf(1000))
                .status(BillStatus.APPROVED)
                .billingMonth(6).billingYear(2026)
                .build();
        User user = User.builder().id(1L).email("finance@utility.rw").roles(Set.of()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(user), null, Set.of()));
    }

    @Test
    void recordPayment_fullPayment_marksBillPaid() {
        PaymentRequest request = new PaymentRequest();
        request.setBillId(1L);
        request.setAmountPaid(BigDecimal.valueOf(1000));
        request.setPaymentMethod(PaymentMethod.MOMO);
        request.setPaymentDate(LocalDate.now());
        request.setReferenceNumber("PAY-001");

        when(billService.getEntity(1L)).thenReturn(bill);
        when(paymentRepository.existsByReferenceNumber("PAY-001")).thenReturn(false);
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(notificationRepository.existsByBillIdAndMessageContainingIgnoreCase(anyLong(), anyString()))
                .thenReturn(false);

        var response = paymentService.recordPayment(request);

        assertEquals(BigDecimal.valueOf(1000), bill.getPaidAmount());
        assertEquals(BillStatus.PAID, bill.getStatus());
        assertEquals(BillStatus.PAID, response.getBillStatus());
        assertEquals("PAY-001", response.getReferenceNumber());
        verify(notificationService).createAndSend(any(), any(), anyString());
        verify(billRepository).save(bill);
    }

    @Test
    void recordPayment_exceedsBalance_throws() {
        PaymentRequest request = new PaymentRequest();
        request.setBillId(1L);
        request.setAmountPaid(BigDecimal.valueOf(1500));
        request.setPaymentMethod(PaymentMethod.CASH);
        request.setPaymentDate(LocalDate.now());
        request.setReferenceNumber("PAY-002");

        when(billService.getEntity(1L)).thenReturn(bill);
        when(paymentRepository.existsByReferenceNumber("PAY-002")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> paymentService.recordPayment(request));
    }
}
