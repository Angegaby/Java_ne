package NE.JAVA.dto.request;

import NE.JAVA.enums.CustomerStatus;
import NE.JAVA.validation.ValidNationalId;
import NE.JAVA.validation.ValidRwandaPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CustomerRequest {

    @NotBlank(message = "Full name cannot be empty")
    @Size(max = 255, message = "Full name must not exceed 255 characters")
    private String fullName;

    @NotBlank(message = "National ID cannot be empty")
    @ValidNationalId
    private String nationalId;

    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Email format is invalid. Use example: user@email.com")
    private String email;

    @NotBlank(message = "Phone number cannot be empty")
    @ValidRwandaPhone
    private String phoneNumber;

    @NotBlank(message = "Address cannot be empty")
    private String address;

    @Past(message = "Date of birth must be a past date")
    private LocalDate dateOfBirth;

    @NotNull(message = "Status is required. Use ACTIVE, INACTIVE, or SUSPENDED")
    private CustomerStatus status;

    private Long userId;
}
