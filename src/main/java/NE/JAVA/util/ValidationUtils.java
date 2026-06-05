package NE.JAVA.util;

import NE.JAVA.entity.Tariff;
import NE.JAVA.enums.TariffType;
import NE.JAVA.exception.BadRequestException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static void validateAge(LocalDate dateOfBirth) {
        if (dateOfBirth == null) {
            return;
        }
        int age = Period.between(dateOfBirth, LocalDate.now()).getYears();
        if (age < 18) {
            throw new BadRequestException("Customer must be at least 18 years old");
        }
    }

    public static void validateNotFutureDate(LocalDate date, String fieldName) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BadRequestException(fieldName + " cannot be in the future");
        }
    }

    public static void validateTariffEffectiveDate(LocalDate effectiveFrom) {
        if (effectiveFrom.isBefore(LocalDate.now().withDayOfMonth(1))) {
            throw new BadRequestException("Tariff effective date cannot be before the current billing month");
        }
    }

    public static void validateVatPercentage(BigDecimal vat) {
        if (vat.compareTo(BigDecimal.ZERO) < 0 || vat.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("VAT must be between 0 and 100 percent");
        }
    }

    public static void validateNonNegative(BigDecimal value, String fieldName) {
        if (value != null && value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException(fieldName + " cannot be negative");
        }
    }

    public static void validatePositive(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException(fieldName + " must be greater than zero");
        }
    }

    public static void validateTierRanges(List<Tariff> activeTariffs, TariffType tariffType,
                                          BigDecimal min, BigDecimal max) {
        if (tariffType != TariffType.TIERED || min == null || max == null) {
            return;
        }
        if (min.compareTo(max) >= 0) {
            throw new BadRequestException("Tier min consumption must be less than max consumption");
        }
        for (Tariff existing : activeTariffs) {
            if (existing.getTariffType() != TariffType.TIERED
                    || existing.getMinConsumption() == null || existing.getMaxConsumption() == null) {
                continue;
            }
            boolean overlaps = min.compareTo(existing.getMaxConsumption()) <= 0
                    && max.compareTo(existing.getMinConsumption()) >= 0;
            if (overlaps) {
                throw new BadRequestException("Tariff tier ranges must not overlap with existing tiers");
            }
        }
    }

    public static void validateMeterNumberFormat(String meterNumber, NE.JAVA.enums.MeterType meterType) {
        if (!meterNumber.matches(ValidationPatterns.METER_NUMBER)) {
            throw new BadRequestException("Meter number must match format WM-##### or EM-#####");
        }
        String prefix = meterType == NE.JAVA.enums.MeterType.WATER ? "WM" : "EM";
        if (!meterNumber.startsWith(prefix + "-")) {
            throw new BadRequestException("Meter number prefix must match meter type (" + prefix + "-)");
        }
    }
}
