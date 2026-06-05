package NE.JAVA.service;

import NE.JAVA.entity.Bill;
import NE.JAVA.entity.Meter;
import NE.JAVA.entity.Tariff;
import NE.JAVA.enums.BillStatus;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.MeterRepository;
import NE.JAVA.util.AppConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OverduePenaltyService {

    private final BillRepository billRepository;
    private final MeterRepository meterRepository;
    private final TariffService tariffService;

    @Transactional
    public void applyOverdueRules(Bill bill) {
        if (bill.getStatus() == BillStatus.PAID || bill.getStatus() == BillStatus.CANCELLED) {
            return;
        }
        LocalDate today = LocalDate.now();
        if (!today.isBefore(bill.getDueDate().plusDays(AppConstants.OVERDUE_PENALTY_DAYS))
                && bill.getPenaltyAmount().compareTo(BigDecimal.ZERO) == 0) {
            Tariff tariff = tariffService.getActiveTariff(
                    bill.getMeter().getMeterType(),
                    LocalDate.of(bill.getBillingYear(), bill.getBillingMonth(), 1));
            BigDecimal penalty = bill.getAmountBeforeTax()
                    .multiply(tariff.getPenaltyPercentage())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            bill.setPenaltyAmount(penalty);
            bill.setTotalAmount(bill.getTotalAmount().add(penalty));
            bill.setOutstandingBalance(bill.getOutstandingBalance().add(penalty));
            bill.setStatus(BillStatus.OVERDUE);
            billRepository.save(bill);
        }

        if (today.isAfter(bill.getDueDate().plusDays(AppConstants.DISCONNECT_AFTER_DAYS))) {
            Meter meter = bill.getMeter();
            if (meter.getStatus() != MeterStatus.DISCONNECTED) {
                meter.setStatus(MeterStatus.DISCONNECTED);
                meterRepository.save(meter);
            }
        }
    }

    @Transactional
    public void processOverdueBills() {
        List<Bill> overdueCandidates = billRepository.findAll().stream()
                .filter(b -> b.getStatus() == BillStatus.UNPAID
                        || b.getStatus() == BillStatus.APPROVED
                        || b.getStatus() == BillStatus.PARTIALLY_PAID
                        || b.getStatus() == BillStatus.OVERDUE)
                .toList();
        overdueCandidates.forEach(this::applyOverdueRules);
    }
}
