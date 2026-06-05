package NE.JAVA.service;

import NE.JAVA.dto.request.CustomerRequest;
import NE.JAVA.dto.response.CustomerResponse;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.CustomerStatus;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.BillRepository;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.MeterRepository;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SearchKeywordUtils;
import NE.JAVA.util.SecurityUtils;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final MeterRepository meterRepository;
    private final BillRepository billRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        validateDuplicates(request, null);
        ValidationUtils.validateAge(request.getDateOfBirth());
        Customer customer = mapToEntity(new Customer(), request);
        customerRepository.save(customer);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.CREATE,
                "Created customer: " + customer.getNationalId(), null, customer.getEmail());
        return EntityMapper.toCustomerResponse(customer);
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = getEntity(id);
        validateDuplicates(request, id);
        ValidationUtils.validateAge(request.getDateOfBirth());
        String oldStatus = customer.getStatus().name();
        mapToEntity(customer, request);
        customerRepository.save(customer);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.UPDATE,
                "Updated customer: " + customer.getNationalId(), oldStatus, customer.getStatus().name());
        return EntityMapper.toCustomerResponse(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        enforceCustomerAccess(id);
        return EntityMapper.toCustomerResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> search(String keyword, CustomerStatus status,
                                         LocalDateTime from, LocalDateTime to, Pageable pageable) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            Customer own = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
            return customerRepository.findById(own.getId())
                    .map(c -> new org.springframework.data.domain.PageImpl<>(
                            java.util.List.of(EntityMapper.toCustomerResponse(c)), pageable, 1))
                    .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        }
        return customerRepository.searchCustomers(SearchKeywordUtils.normalize(keyword), status, from, to, pageable)
                .map(EntityMapper::toCustomerResponse);
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = getEntity(id);
        if (meterRepository.existsByCustomerId(id) || billRepository.existsByCustomerId(id)) {
            throw new BadRequestException(
                    "Cannot delete customer with meters, readings, or bills. "
                            + "Use PUT /api/v1/customers/" + id + " to set status to INACTIVE instead.");
        }
        customerRepository.delete(customer);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.DELETE,
                "Deleted customer: " + customer.getNationalId());
    }

    public Customer getEntity(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    private void enforceCustomerAccess(Long customerId) {
        if (SecurityUtils.hasRole("ROLE_CUSTOMER")) {
            Customer own = customerRepository.findByUserId(SecurityUtils.getCurrentUser().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not linked"));
            if (!own.getId().equals(customerId)) {
                throw new org.springframework.security.access.AccessDeniedException("Access denied");
            }
        }
    }

    private void validateDuplicates(CustomerRequest request, Long id) {
        boolean nationalIdExists = id == null
                ? customerRepository.existsByNationalId(request.getNationalId())
                : customerRepository.existsByNationalIdAndIdNot(request.getNationalId(), id);
        boolean emailExists = id == null
                ? customerRepository.existsByEmail(request.getEmail())
                : customerRepository.existsByEmailAndIdNot(request.getEmail(), id);
        boolean phoneExists = id == null
                ? customerRepository.existsByPhoneNumber(request.getPhoneNumber())
                : customerRepository.existsByPhoneNumberAndIdNot(request.getPhoneNumber(), id);
        if (nationalIdExists) {
            throw new DuplicateResourceException("Customer with national ID already exists");
        }
        if (emailExists) {
            throw new DuplicateResourceException("Customer with email already exists");
        }
        if (phoneExists) {
            throw new DuplicateResourceException("Customer with phone number already exists");
        }
    }

    private Customer mapToEntity(Customer customer, CustomerRequest request) {
        customer.setFullName(request.getFullName());
        customer.setNationalId(request.getNationalId());
        customer.setEmail(request.getEmail());
        customer.setPhoneNumber(request.getPhoneNumber());
        customer.setAddress(request.getAddress());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setStatus(request.getStatus());
        if (request.getUserId() != null) {
            User user = userRepository.findById(request.getUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            customer.setUser(user);
            user.setCustomer(customer);
        }
        return customer;
    }
}
