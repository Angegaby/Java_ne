package NE.JAVA.service;

import NE.JAVA.entity.*;
import NE.JAVA.enums.*;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.security.CustomUserDetails;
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
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillServiceTest {

    @Mock private BillRepository billRepository;
    @Mock private NE.JAVA.repository.MeterReadingRepository meterReadingRepository;
    @Mock private TariffService tariffService;
    @Mock private CustomerRepository customerRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private OverduePenaltyService overduePenaltyService;
    @Mock private NotificationService notificationService;

    @InjectMocks private BillService billService;

    private MeterReading reading;
    private Tariff tariff;
    private User user;

    @BeforeEach
    void setUp() {
        Customer customer = Customer.builder()
                .id(1L).fullName("John Doe").status(CustomerStatus.ACTIVE).build();
        Meter meter = Meter.builder()
                .id(1L).customer(customer).meterType(MeterType.WATER).status(MeterStatus.ACTIVE).build();
        reading = MeterReading.builder()
                .id(1L).meter(meter).consumption(BigDecimal.valueOf(10))
                .billingMonth(6).billingYear(2026).readingDate(LocalDate.now()).build();
        tariff = Tariff.builder()
                .tariffType(TariffType.FLAT).pricePerUnit(BigDecimal.valueOf(500))
                .fixedCharge(BigDecimal.valueOf(2000)).vatPercentage(BigDecimal.valueOf(18))
                .penaltyPercentage(BigDecimal.valueOf(5)).build();
        user = User.builder().id(1L).email("angegaby200@gmail.com").roles(Set.of()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(user), null, Set.of()));
    }

    @Test
    void generateBillFromReading_success() {
        when(billRepository.existsByMeterIdAndBillingMonthAndBillingYear(1L, 6, 2026)).thenReturn(false);
        when(tariffService.getActiveTariffs(MeterType.WATER, LocalDate.of(2026, 6, 1))).thenReturn(List.of(tariff));
        when(tariffService.resolvePrimaryTariff(List.of(tariff), MeterType.WATER)).thenReturn(tariff);
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill b = inv.getArgument(0);
            b.setId(1L);
            return b;
        });

        var response = billService.generateBillFromReading(reading);

        assertNotNull(response.getBillReference());
        assertEquals(BillStatus.UNPAID, response.getStatus());
        verify(billRepository).save(any(Bill.class));
    }

    @Test
    void generateBillFromReading_inactiveCustomer_throws() {
        reading.getMeter().getCustomer().setStatus(CustomerStatus.INACTIVE);
        assertThrows(BadRequestException.class, () -> billService.generateBillFromReading(reading));
    }

    @Test
    void generateBillFromReading_duplicateBill_throws() {
        when(billRepository.existsByMeterIdAndBillingMonthAndBillingYear(1L, 6, 2026)).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> billService.generateBillFromReading(reading));
    }
}
