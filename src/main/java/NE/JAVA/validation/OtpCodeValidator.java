package NE.JAVA.validation;

import NE.JAVA.util.FieldValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class OtpCodeValidator implements ConstraintValidator<ValidOtpCode, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        String error = FieldValidationMessages.otpCode(value);
        if (error == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(error).addConstraintViolation();
        return false;
    }
}
