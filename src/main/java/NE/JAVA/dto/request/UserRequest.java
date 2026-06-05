package NE.JAVA.dto.request;

import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.RoleName;
import NE.JAVA.validation.ValidPassword;
import NE.JAVA.validation.ValidRwandaPhone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class UserRequest {

    @NotBlank(message = "First name cannot be empty")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Last name cannot be empty")
    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Email format is invalid. Use example: user@email.com")
    private String email;

    @NotBlank(message = "Phone number cannot be empty")
    @ValidRwandaPhone
    private String phoneNumber;

    @ValidPassword
    private String password;

    @NotNull(message = "Status is required. Use ACTIVE or INACTIVE")
    private RecordStatus status;

    @NotNull(message = "Role cannot be empty")
    @Size(min = 1, message = "At least one role is required")
    private Set<RoleName> roles;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
