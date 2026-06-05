package NE.JAVA.dto.request;

import NE.JAVA.validation.ValidNationalId;
import NE.JAVA.validation.ValidPassword;
import NE.JAVA.validation.ValidRwandaPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CustomerRegisterRequest {

    @NotBlank(message = "First name cannot be empty")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Last name cannot be empty")
    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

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

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be a past date")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Password cannot be empty")
    @ValidPassword
    private String password;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
