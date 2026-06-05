package NE.JAVA.service;

import NE.JAVA.dto.request.PaymentRequest;
import NE.JAVA.dto.response.PaymentResponse;
import NE.JAVA.entity.Bill;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.Payment;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.BillStatus;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.NotificationRepository;
import NE.JAVA.repository.PaymentRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.MonthYearFormatter;
import NE.JAVA.util.SearchKeywordUtils;
import NE.JAVA.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Records payments made by Finance/Admin on behalf of customers.
 * Bill status becomes PAID or PARTIALLY_PAID immediately when payment is saved.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final BillService billService;
    private final CustomerRepository customerRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        if (request.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be positive");
        }
        if (paymentRepository.existsByReferenceNumber(request.getReferenceNumber())) {
            throw new DuplicateResourceException("Payment reference already exists");
        }

        Bill bill = billService.getEntity(request.getBillId());
        if (bill.getStatus() == BillStatus.UNPAID) {
            throw new BadRequestException("Bill must be approved by Finance before payment");
        }
        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new BadRequestException("Cannot pay a cancelled bill");
        }
        if (bill.getStatus() == BillStatus.PAID) {
            throw new BadRequestException("Bill is already fully paid");
        }
        if (request.getAmountPaid().compareTo(bill.getOutstandingBalance()) > 0) {
            throw new BadRequestException("Payment cannot exceed outstanding balance");
        }

        Payment payment = Payment.builder()
                .bill(bill)
                .amountPaid(request.getAmountPaid())
                .paymentMethod(request.getPaymentMethod())
                .paymentDate(request.getPaymentDate())
                .referenceNumber(request.getReferenceNumber())
                .build();
        paymentRepository.save(payment);

        BigDecimal newPaidAmount = bill.getPaidAmount().add(request.getAmountPaid());
        BigDecimal newOutstanding = bill.getTotalAmount().subtract(newPaidAmount);
        bill.setPaidAmount(newPaidAmount);
        bill.setOutstandingBalance(newOutstanding);

        if (newOutstanding.compareTo(BigDecimal.ZERO) == 0) {
            bill.setStatus(BillStatus.PAID);
        } else {
            bill.setStatus(BillStatus.PARTIALLY_PAID);
        }
        billRepository.save(bill);

        String emailBody = MonthYearFormatter.paymentConfirmationMessage(
                bill.getCustomer().getFullName(),
                bill.getBillingMonth(),
                bill.getBillingYear(),
                newOutstanding.toPlainString());
        if (!notificationRepository.existsByBillIdAndMessageContainingIgnoreCase(bill.getId(), "payment has been received")
                && !notificationRepository.existsByBillIdAndMessageContainingIgnoreCase(bill.getId(), "Payment received")) {
            notificationService.createAndSend(bill.getCustomer(), bill, emailBody);
        }

        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.PAYMENT,
                "Payment recorded for bill " + bill.getBillReference() + " -> status " + bill.getStatus());

        return EntityMapper.toPaymentResponse(payment, bill);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
        enforceCustomerAccess(payment.getBill());
        return EntityMapper.toPaymentResponse(payment, payment.getBill());
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> search(String keyword, NE.JAVA.enums.PaymentMethod method,
                                        Long billId, Long customerId, LocalDate from, LocalDate to,
                                        LocalDateTime createdFrom, LocalDateTime createdTo, Pageable pageable) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            customerId = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .map(Customer::getId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
        }
        return paymentRepository.searchPayments(SearchKeywordUtils.normalize(keyword), method, billId, customerId,
                        from, to, createdFrom, createdTo, pageable)
                .map(payment -> EntityMapper.toPaymentResponse(payment, payment.getBill()));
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
}
