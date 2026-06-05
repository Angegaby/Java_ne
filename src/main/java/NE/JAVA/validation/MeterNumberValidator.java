package NE.JAVA.validation;

import NE.JAVA.util.FieldValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MeterNumberValidator implements ConstraintValidator<ValidMeterNumber, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        String error = FieldValidationMessages.meterNumber(value);
        if (error == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(error).addConstraintViolation();
        return false;
    }
}
