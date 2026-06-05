package NE.JAVA.service;

import NE.JAVA.dto.response.NotificationResponse;
import NE.JAVA.entity.Bill;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.Notification;
import NE.JAVA.enums.NotificationStatus;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.NotificationRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Manages in-app notifications and sends the same content by email.
 * PENDING = saved but email not sent yet; SENT = emailed successfully.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerRepository customerRepository;
    private final MailNotificationService mailNotificationService;

    @Transactional(readOnly = true)
    public Page<NotificationResponse> search(Long customerId, NotificationStatus status, Pageable pageable) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            customerId = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .map(Customer::getId)
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
        }
        return notificationRepository.searchNotifications(customerId, status, pageable)
                .map(EntityMapper::toNotificationResponse);
    }

    @Transactional(readOnly = true)
    public NotificationResponse getById(Long id) {
        Notification notification = getEntity(id);
        enforceCustomerAccess(notification);
        return EntityMapper.toNotificationResponse(notification);
    }

    /** Sends email for a pending DB notification (e.g. created by bill trigger). */
    @Transactional
    public void dispatchPendingForBill(Long billId) {
        notificationRepository.findTopByBillIdAndStatusOrderByCreatedAtDesc(billId, NotificationStatus.PENDING)
                .ifPresent(this::dispatchEmail);
    }

    /** Creates or updates the single notification for a bill, then emails the customer. */
    @Transactional
    public NotificationResponse createAndSend(Customer customer, Bill bill, String message) {
        if (customer.getEmail() == null || customer.getEmail().isBlank()) {
            throw new ResourceNotFoundException("Customer email is required to send notification");
        }
        Notification notification;
        if (bill != null && bill.getId() != null) {
            notification = notificationRepository.findTopByBillIdOrderByCreatedAtDesc(bill.getId())
                    .orElseGet(() -> Notification.builder()
                            .customer(customer)
                            .bill(bill)
                            .createdAt(LocalDateTime.now())
                            .build());
        } else {
            notification = Notification.builder()
                    .customer(customer)
                    .bill(bill)
                    .createdAt(LocalDateTime.now())
                    .build();
        }
        notification.setCustomer(customer);
        notification.setBill(bill);
        notification.setMessage(message);
        notification.setStatus(NotificationStatus.PENDING);
        if (notification.getCreatedAt() == null) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        notificationRepository.save(notification);
        return EntityMapper.toNotificationResponse(dispatchEmail(notification));
    }

    @Transactional
    public NotificationResponse markAsSent(Long id) {
        Notification notification = getEntity(id);
        return EntityMapper.toNotificationResponse(dispatchEmail(notification));
    }

    private Notification dispatchEmail(Notification notification) {
        try {
            mailNotificationService.send(
                    notification.getCustomer().getEmail(),
                    "Utility Billing Notification",
                    notification.getMessage());
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
        } catch (Exception ex) {
            log.error("Failed to send notification email to {}", notification.getCustomer().getEmail(), ex);
            notification.setStatus(NotificationStatus.FAILED);
        }
        return notificationRepository.save(notification);
    }

    private Notification getEntity(Long id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + id));
    }

    private void enforceCustomerAccess(Notification notification) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            Customer own = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
            if (!notification.getCustomer().getId().equals(own.getId())) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied");
            }
        }
    }
}
