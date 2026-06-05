package NE.JAVA.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Email format is invalid. Use example: user@email.com")
    private String email;

    @NotBlank(message = "Password cannot be empty")
    private String password;
}
