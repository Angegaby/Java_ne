package NE.JAVA.exception;

import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.util.FieldValidationMessages;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler({DuplicateResourceException.class, BadRequestException.class})
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler({UnauthorizedException.class, BadCredentialsException.class})
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error("Access denied"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.<Map<String, String>>builder()
                        .success(false)
                        .message("Validation failed")
                        .data(errors)
                        .build());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        String message = "This record cannot be deleted because other data still references it.";
        String detail = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        if (detail != null && detail.contains("violates foreign key constraint")) {
            message = "Cannot delete: related meters, readings, bills, or payments still exist. "
                    + "Set the record to INACTIVE instead of deleting it.";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(message));
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadSort(PropertyReferenceException ex) {
        return badSortResponse();
    }

    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDataAccess(InvalidDataAccessApiUsageException ex) {
        if (ex.getCause() instanceof PropertyReferenceException) {
            return badSortResponse();
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Invalid request parameter"));
    }

    private ResponseEntity<ApiResponse<Void>> badSortResponse() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(
                "Invalid sort field. Leave sort empty or use: id, fullName, email, createdAt"));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleJsonParse(HttpMessageNotReadableException ex) {
        Map<String, String> errors = new HashMap<>();
        String field = "request";
        String message = "Invalid request body";

        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException invalidFormat) {
            field = resolveFieldName(invalidFormat);
            if (invalidFormat.getTargetType() == LocalDate.class) {
                message = FieldValidationMessages.dateOfBirthParseError(invalidFormat.getOriginalMessage());
            } else {
                message = "Invalid value for " + field;
            }
        } else if (cause instanceof JsonMappingException mapping) {
            field = resolveFieldName(mapping);
            message = mapping.getOriginalMessage() != null
                    ? simplifyJacksonMessage(mapping.getOriginalMessage())
                    : "Invalid value for " + field;
        } else if (ex.getMessage() != null) {
            message = simplifyJacksonMessage(ex.getMessage());
        }

        errors.put(field, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.<Map<String, String>>builder()
                        .success(false)
                        .message("Validation failed")
                        .data(errors)
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("An unexpected error occurred. Please try again."));
    }

    private String resolveFieldName(JsonMappingException exception) {
        if (exception.getPath() != null && !exception.getPath().isEmpty()) {
            return exception.getPath().get(exception.getPath().size() - 1).getFieldName();
        }
        return "request";
    }

    private String simplifyJacksonMessage(String raw) {
        if (raw.contains("Invalid value for MonthOfYear")) {
            return FieldValidationMessages.dateOfBirthParseError(raw);
        }
        if (raw.contains("Invalid value for DayOfMonth")) {
            return FieldValidationMessages.dateOfBirthParseError(raw);
        }
        if (raw.contains("LocalDate")) {
            return FieldValidationMessages.dateOfBirthParseError(raw);
        }
        return raw;
    }
}
