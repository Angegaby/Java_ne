package NE.JAVA.service;

import NE.JAVA.dto.request.BillGenerateRequest;
import NE.JAVA.dto.response.BillResponse;
import NE.JAVA.entity.Bill;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.Meter;
import NE.JAVA.entity.MeterReading;
import NE.JAVA.entity.Tariff;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.BillStatus;
import NE.JAVA.enums.CustomerStatus;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.enums.TariffType;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.MeterReadingRepository;
import NE.JAVA.util.BillReferenceGenerator;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SearchKeywordUtils;
import NE.JAVA.util.SecurityUtils;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BillService {

    private final BillRepository billRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final TariffService tariffService;
    private final CustomerRepository customerRepository;
    private final AuditLogService auditLogService;
    private final OverduePenaltyService overduePenaltyService;
    private final NotificationService notificationService;

    @Transactional
    public BillResponse generateBill(BillGenerateRequest request) {
        MeterReading reading = meterReadingRepository.findById(request.getMeterReadingId())
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found"));
        if (!reading.getBillingMonth().equals(request.getBillingMonth())
                || !reading.getBillingYear().equals(request.getBillingYear())) {
            throw new BadRequestException("Billing period does not match meter reading");
        }
        return generateBillFromReading(reading);
    }

    @Transactional
    public BillResponse generateBillFromReading(MeterReading reading) {
        Meter meter = reading.getMeter();
        Customer customer = meter.getCustomer();

        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new BadRequestException("Inactive customers cannot receive bills");
        }
        if (meter.getStatus() != MeterStatus.ACTIVE) {
            throw new BadRequestException("Inactive or disconnected meters cannot receive bills");
        }
        if (reading.getConsumption().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Consumption must be greater than zero");
        }
        if (billRepository.existsByMeterIdAndBillingMonthAndBillingYear(
                meter.getId(), reading.getBillingMonth(), reading.getBillingYear())) {
            throw new DuplicateResourceException("Bill already exists for this meter and billing period");
        }

        LocalDate billingDate = LocalDate.of(reading.getBillingYear(), reading.getBillingMonth(), 1);
        List<Tariff> activeTariffs = tariffService.getActiveTariffs(meter.getMeterType(), billingDate);
        if (activeTariffs.isEmpty()) {
            throw new ResourceNotFoundException("No active tariff found for " + meter.getMeterType());
        }
        Tariff primaryTariff = tariffService.resolvePrimaryTariff(activeTariffs, meter.getMeterType());

        BigDecimal consumption = reading.getConsumption();
        BigDecimal amountBeforeTax = calculateAmountBeforeTax(activeTariffs, consumption);
        BigDecimal taxAmount = amountBeforeTax.multiply(primaryTariff.getVatPercentage())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal fixedCharge = primaryTariff.getFixedCharge();
        BigDecimal penaltyAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = amountBeforeTax.add(taxAmount).add(fixedCharge).add(penaltyAmount);

        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Bill amount cannot be negative");
        }

        Bill bill = Bill.builder()
                .billReference(BillReferenceGenerator.generate())
                .customer(customer)
                .meter(meter)
                .meterReading(reading)
                .billingMonth(reading.getBillingMonth())
                .billingYear(reading.getBillingYear())
                .consumption(consumption)
                .amountBeforeTax(amountBeforeTax)
                .taxAmount(taxAmount)
                .fixedCharge(fixedCharge)
                .penaltyAmount(penaltyAmount)
                .totalAmount(totalAmount)
                .paidAmount(BigDecimal.ZERO)
                .outstandingBalance(totalAmount)
                .dueDate(reading.getReadingDate().plusDays(30))
                .status(BillStatus.UNPAID)
                .build();

        billRepository.save(bill);
        notificationService.dispatchPendingForBill(bill.getId());
        User actor = resolveCurrentUser();
        auditLogService.log(actor, AuditAction.BILL_GENERATION,
                "Generated bill " + bill.getBillReference(), null, bill.getTotalAmount().toPlainString());
        return EntityMapper.toBillResponse(bill);
    }

    @Transactional
    public BillResponse approve(Long id) {
        Bill bill = getEntity(id);
        if (bill.getStatus() == BillStatus.APPROVED) {
            throw new BadRequestException("Bill is already approved");
        }
        if (bill.getStatus() != BillStatus.UNPAID && bill.getStatus() != BillStatus.OVERDUE) {
            throw new BadRequestException("Only unpaid bills can be approved");
        }
        String oldStatus = bill.getStatus().name();
        bill.setStatus(BillStatus.APPROVED);
        bill.setApprovedAt(LocalDateTime.now());
        billRepository.save(bill);
        String approvalMessage = "Dear " + bill.getCustomer().getFullName() + ",\n"
                + "Your utility bill " + bill.getBillReference() + " for "
                + bill.getBillingMonth() + "/" + bill.getBillingYear()
                + " has been approved. Amount due: " + bill.getOutstandingBalance() + " FRW. You may now pay.";
        notificationService.createAndSend(bill.getCustomer(), bill, approvalMessage);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.APPROVE,
                "Finance approved bill " + bill.getBillReference(), oldStatus, BillStatus.APPROVED.name());
        return EntityMapper.toBillResponse(bill);
    }

    @Transactional
    public BillResponse getById(Long id) {
        Bill bill = getEntity(id);
        overduePenaltyService.applyOverdueRules(bill);
        enforceCustomerAccess(bill);
        return EntityMapper.toBillResponse(bill);
    }

    @Transactional
    public Page<BillResponse> search(String keyword, BillStatus status, Long customerId,
                                     Integer month, Integer year, LocalDateTime from,
                                     LocalDateTime to, Pageable pageable) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            customerId = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .map(Customer::getId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
        }
        return billRepository.searchBills(SearchKeywordUtils.normalize(keyword), status, customerId, month, year,
                        from, to, pageable)
                .map(bill -> {
                    overduePenaltyService.applyOverdueRules(bill);
                    return EntityMapper.toBillResponse(bill);
                });
    }

    public Bill getEntity(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with id: " + id));
    }

    private User resolveCurrentUser() {
        try {
            return SecurityUtils.getCurrentUser();
        } catch (Exception ex) {
            return null;
        }
    }

    private void enforceCustomerAccess(Bill bill) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            Customer own = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
            if (!bill.getCustomer().getId().equals(own.getId())) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied");
            }
        }
    }

    private BigDecimal calculateAmountBeforeTax(List<Tariff> tariffs, BigDecimal consumption) {
        Optional<Tariff> flatTariff = tariffs.stream()
                .filter(t -> t.getTariffType() == TariffType.FLAT)
                .max(Comparator.comparing(Tariff::getVersion));
        if (flatTariff.isPresent()) {
            return consumption.multiply(flatTariff.get().getPricePerUnit()).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal total = BigDecimal.ZERO;
        List<Tariff> tiers = tariffs.stream()
                .filter(t -> t.getTariffType() == TariffType.TIERED)
                .sorted(Comparator.comparing(t -> t.getMinConsumption() != null ? t.getMinConsumption() : BigDecimal.ZERO))
                .toList();
        for (Tariff tier : tiers) {
            BigDecimal min = tier.getMinConsumption() != null ? tier.getMinConsumption() : BigDecimal.ZERO;
            BigDecimal max = tier.getMaxConsumption() != null ? tier.getMaxConsumption() : consumption;
            BigDecimal tierUnits = consumption.min(max).subtract(min).max(BigDecimal.ZERO);
            if (tierUnits.compareTo(BigDecimal.ZERO) > 0) {
                total = total.add(tierUnits.multiply(tier.getPricePerUnit()));
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
