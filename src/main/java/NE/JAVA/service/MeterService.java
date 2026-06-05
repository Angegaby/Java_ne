package NE.JAVA.service;

import NE.JAVA.dto.request.MeterRequest;
import NE.JAVA.dto.response.MeterResponse;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.Meter;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.CustomerStatus;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.enums.MeterType;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.MeterRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SearchKeywordUtils;
import NE.JAVA.util.SecurityUtils;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MeterService {

    private final MeterRepository meterRepository;
    private final CustomerService customerService;
    private final AuditLogService auditLogService;

    @Transactional
    public MeterResponse create(MeterRequest request) {
        if (meterRepository.existsByMeterNumber(request.getMeterNumber())) {
            throw new DuplicateResourceException("Meter number already exists");
        }
        ValidationUtils.validateMeterNumberFormat(request.getMeterNumber(), request.getMeterType());
        validateInstallationDate(request.getInstallationDate());
        Customer customer = customerService.getEntity(request.getCustomerId());
        if (customer.getStatus() == CustomerStatus.SUSPENDED) {
            throw new BadRequestException("Cannot assign meter to a suspended customer");
        }

        Meter meter = Meter.builder()
                .customer(customer)
                .meterNumber(request.getMeterNumber())
                .meterType(request.getMeterType())
                .installationDate(request.getInstallationDate())
                .status(request.getStatus())
                .build();
        meterRepository.save(meter);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.CREATE,
                "Assigned meter " + meter.getMeterNumber() + " to customer " + customer.getFullName());
        return EntityMapper.toMeterResponse(meter);
    }

    @Transactional
    public MeterResponse update(Long id, MeterRequest request) {
        Meter meter = getEntity(id);
        if (!meter.getMeterNumber().equals(request.getMeterNumber())
                && meterRepository.existsByMeterNumberAndIdNot(request.getMeterNumber(), id)) {
            throw new DuplicateResourceException("Meter number already exists");
        }
        ValidationUtils.validateMeterNumberFormat(request.getMeterNumber(), request.getMeterType());
        validateInstallationDate(request.getInstallationDate());
        meter.setCustomer(customerService.getEntity(request.getCustomerId()));
        meter.setMeterNumber(request.getMeterNumber());
        meter.setMeterType(request.getMeterType());
        meter.setInstallationDate(request.getInstallationDate());
        meter.setStatus(request.getStatus());
        meterRepository.save(meter);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.UPDATE,
                "Updated meter: " + meter.getMeterNumber());
        return EntityMapper.toMeterResponse(meter);
    }

    @Transactional(readOnly = true)
    public MeterResponse getById(Long id) {
        return EntityMapper.toMeterResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<MeterResponse> search(String keyword, MeterStatus status, MeterType meterType,
                                      Long customerId, LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return meterRepository.searchMeters(SearchKeywordUtils.normalize(keyword), status, meterType, customerId,
                        from, to, pageable)
                .map(EntityMapper::toMeterResponse);
    }

    @Transactional
    public void delete(Long id) {
        Meter meter = getEntity(id);
        meterRepository.delete(meter);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.DELETE,
                "Deleted meter: " + meter.getMeterNumber());
    }

    public Meter getEntity(Long id) {
        return meterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found with id: " + id));
    }

    private void validateInstallationDate(LocalDate installationDate) {
        ValidationUtils.validateNotFutureDate(installationDate, "Installation date");
    }
}
