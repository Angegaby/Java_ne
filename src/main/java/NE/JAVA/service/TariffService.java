package NE.JAVA.service;

import NE.JAVA.dto.request.TariffRequest;
import NE.JAVA.dto.response.TariffResponse;
import NE.JAVA.entity.Tariff;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.MeterType;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.TariffType;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.TariffRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SecurityUtils;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TariffService {

    private final TariffRepository tariffRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public TariffResponse create(TariffRequest request) {
        validateTariffForCreate(request);
        Integer maxVersion = tariffRepository.findMaxVersionByMeterType(request.getMeterType());
        int nextVersion = maxVersion == null ? 1 : maxVersion + 1;

        List<Tariff> existing = getActiveTariffs(request.getMeterType(), request.getEffectiveFrom());
        ValidationUtils.validateTierRanges(existing, request.getTariffType(),
                request.getMinConsumption(), request.getMaxConsumption());

        Tariff tariff = Tariff.builder()
                .meterType(request.getMeterType())
                .tariffType(request.getTariffType())
                .pricePerUnit(request.getPricePerUnit())
                .minConsumption(request.getMinConsumption())
                .maxConsumption(request.getMaxConsumption())
                .fixedCharge(request.getFixedCharge())
                .vatPercentage(request.getVatPercentage())
                .penaltyPercentage(request.getPenaltyPercentage())
                .effectiveFrom(request.getEffectiveFrom())
                .effectiveTo(request.getEffectiveTo())
                .version(nextVersion)
                .status(request.getStatus())
                .build();
        tariffRepository.save(tariff);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.CREATE,
                "Tariff created for " + request.getMeterType() + " v" + nextVersion);
        return EntityMapper.toTariffResponse(tariff);
    }

    @Transactional
    public TariffResponse update(Long id, TariffRequest request) {
        Tariff tariff = getEntity(id);
        validateTariffForUpdate(request, tariff);

        List<Tariff> existing = getActiveTariffs(request.getMeterType(), request.getEffectiveFrom()).stream()
                .filter(t -> !t.getId().equals(id))
                .toList();
        ValidationUtils.validateTierRanges(existing, request.getTariffType(),
                request.getMinConsumption(), request.getMaxConsumption());

        tariff.setMeterType(request.getMeterType());
        tariff.setTariffType(request.getTariffType());
        tariff.setPricePerUnit(request.getPricePerUnit());
        tariff.setMinConsumption(request.getMinConsumption());
        tariff.setMaxConsumption(request.getMaxConsumption());
        tariff.setFixedCharge(request.getFixedCharge());
        tariff.setVatPercentage(request.getVatPercentage());
        tariff.setPenaltyPercentage(request.getPenaltyPercentage());
        tariff.setEffectiveFrom(request.getEffectiveFrom());
        tariff.setEffectiveTo(request.getEffectiveTo());
        tariff.setStatus(request.getStatus());
        tariffRepository.save(tariff);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.UPDATE, "Updated tariff id: " + id);
        return EntityMapper.toTariffResponse(tariff);
    }

    @Transactional(readOnly = true)
    public TariffResponse getById(Long id) {
        return EntityMapper.toTariffResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<TariffResponse> search(MeterType meterType, RecordStatus status, Pageable pageable) {
        return tariffRepository.searchTariffs(meterType, status, pageable)
                .map(EntityMapper::toTariffResponse);
    }

    @Transactional(readOnly = true)
    public List<Tariff> getActiveTariffs(MeterType meterType, LocalDate billingDate) {
        List<Tariff> tariffs = tariffRepository.findActiveTariffs(
                meterType, billingDate, RecordStatus.ACTIVE, PageRequest.of(0, 100));
        if (tariffs.isEmpty()) {
            return tariffs;
        }
        int maxVersion = tariffs.stream()
                .mapToInt(Tariff::getVersion)
                .max()
                .orElse(1);
        return tariffs.stream()
                .filter(t -> t.getVersion() == maxVersion)
                .sorted(Comparator.comparing(t -> t.getMinConsumption() != null ? t.getMinConsumption() : java.math.BigDecimal.ZERO))
                .toList();
    }

    public Tariff getActiveTariff(MeterType meterType, LocalDate billingDate) {
        return resolvePrimaryTariff(getActiveTariffs(meterType, billingDate), meterType);
    }

    public Tariff resolvePrimaryTariff(List<Tariff> tariffs, MeterType meterType) {
        return tariffs.stream()
                .max(Comparator.comparing(Tariff::getVersion)
                        .thenComparing(t -> t.getTariffType() == TariffType.FLAT ? 1 : 0))
                .orElseThrow(() -> new ResourceNotFoundException("No active tariff found for " + meterType));
    }

    public Tariff getEntity(Long id) {
        return tariffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tariff not found with id: " + id));
    }

    private void validateTariffForCreate(TariffRequest request) {
        ValidationUtils.validateTariffEffectiveDate(request.getEffectiveFrom());
        validateCommonTariffRules(request);
    }

    private void validateTariffForUpdate(TariffRequest request, Tariff existing) {
        validateCommonTariffRules(request);
        if (!request.getEffectiveFrom().equals(existing.getEffectiveFrom())) {
            ValidationUtils.validateTariffEffectiveDate(request.getEffectiveFrom());
        }
    }

    private void validateCommonTariffRules(TariffRequest request) {
        ValidationUtils.validatePositive(request.getPricePerUnit(), "Price per unit");
        ValidationUtils.validateVatPercentage(request.getVatPercentage());
        ValidationUtils.validateNonNegative(request.getFixedCharge(), "Service charge");
        ValidationUtils.validateNonNegative(request.getPenaltyPercentage(), "Late penalty");
        if (request.getTariffType() == TariffType.TIERED) {
            if (request.getMinConsumption() == null || request.getMaxConsumption() == null) {
                throw new NE.JAVA.exception.BadRequestException("Tiered tariff requires min and max consumption");
            }
        }
    }
}
