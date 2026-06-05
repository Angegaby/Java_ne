package NE.JAVA.service;

import NE.JAVA.dto.request.MeterReadingRequest;
import NE.JAVA.dto.response.BillResponse;
import NE.JAVA.dto.response.MeterReadingResponse;
import NE.JAVA.entity.Meter;
import NE.JAVA.entity.MeterReading;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.MeterStatus;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.MeterReadingRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SecurityUtils;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MeterReadingService {

    private final MeterReadingRepository meterReadingRepository;
    private final MeterService meterService;
    private final AuditLogService auditLogService;
    @Lazy
    private final BillService billService;

    @Transactional
    public MeterReadingWithBillResponse capture(MeterReadingRequest request) {
        Meter meter = meterService.getEntity(request.getMeterId());
        if (meter.getStatus() != MeterStatus.ACTIVE) {
            throw new BadRequestException("Meter must be ACTIVE to capture readings");
        }
        if (request.getCurrentReading().compareTo(request.getPreviousReading()) <= 0) {
            throw new BadRequestException("Current reading must be greater than previous reading");
        }
        ValidationUtils.validateNotFutureDate(request.getReadingDate(), "Reading date");
        if (meterReadingRepository.existsByMeterIdAndBillingMonthAndBillingYear(
                request.getMeterId(), request.getBillingMonth(), request.getBillingYear())) {
            throw new DuplicateResourceException("Only one reading per meter per month and year is allowed");
        }

        BigDecimal consumption = request.getCurrentReading().subtract(request.getPreviousReading());
        if (consumption.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Consumption cannot be negative");
        }

        MeterReading reading = MeterReading.builder()
                .meter(meter)
                .previousReading(request.getPreviousReading())
                .currentReading(request.getCurrentReading())
                .consumption(consumption)
                .readingDate(request.getReadingDate())
                .billingMonth(request.getBillingMonth())
                .billingYear(request.getBillingYear())
                .build();
        meterReadingRepository.save(reading);

        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.CREATE,
                "Operator recorded reading for meter: " + meter.getMeterNumber(),
                String.valueOf(request.getPreviousReading()), String.valueOf(request.getCurrentReading()));

        BillResponse bill = billService.generateBillFromReading(reading);

        return new MeterReadingWithBillResponse(
                EntityMapper.toMeterReadingResponse(reading), bill);
    }

    @Transactional(readOnly = true)
    public MeterReadingResponse getById(Long id) {
        return EntityMapper.toMeterReadingResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<MeterReadingResponse> search(Long meterId, Integer month, Integer year,
                                             LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return meterReadingRepository.searchReadings(meterId, month, year, from, to, pageable)
                .map(EntityMapper::toMeterReadingResponse);
    }

    public MeterReading getEntity(Long id) {
        return meterReadingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter reading not found with id: " + id));
    }

    public record MeterReadingWithBillResponse(MeterReadingResponse reading, BillResponse bill) {
    }
}
