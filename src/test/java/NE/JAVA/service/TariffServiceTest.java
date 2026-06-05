package NE.JAVA.service;

import NE.JAVA.dto.request.TariffRequest;
import NE.JAVA.entity.Tariff;
import NE.JAVA.entity.User;
import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.TariffType;
import NE.JAVA.repository.TariffRepository;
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
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TariffServiceTest {

    @Mock private TariffRepository tariffRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private TariffService tariffService;

    private Tariff existing;

    @BeforeEach
    void setUp() {
        User user = User.builder().id(1L).email("angegaby200@gmail.com").roles(Set.of()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(user), null, Set.of()));

        existing = Tariff.builder()
                .id(1L)
                .meterType(MeterType.WATER)
                .tariffType(TariffType.FLAT)
                .pricePerUnit(BigDecimal.valueOf(500))
                .fixedCharge(BigDecimal.valueOf(2000))
                .vatPercentage(BigDecimal.valueOf(18))
                .penaltyPercentage(BigDecimal.valueOf(5))
                .effectiveFrom(LocalDate.of(2026, 1, 1))
                .version(1)
                .status(RecordStatus.ACTIVE)
                .build();
    }

    @Test
    void update_keepsPastEffectiveDateWhenUnchanged() {
        TariffRequest request = new TariffRequest();
        request.setMeterType(MeterType.WATER);
        request.setTariffType(TariffType.FLAT);
        request.setPricePerUnit(BigDecimal.valueOf(575));
        request.setFixedCharge(BigDecimal.valueOf(2000));
        request.setVatPercentage(BigDecimal.valueOf(18));
        request.setPenaltyPercentage(BigDecimal.valueOf(5));
        request.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        request.setStatus(RecordStatus.ACTIVE);

        when(tariffRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(tariffRepository.findActiveTariffs(any(), any(), any(), any())).thenReturn(List.of(existing));
        when(tariffRepository.save(any(Tariff.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = tariffService.update(1L, request);

        assertEquals(BigDecimal.valueOf(575), response.getPricePerUnit());
        verify(tariffRepository).save(any(Tariff.class));
    }
}
