package NE.JAVA.dto.request;

import NE.JAVA.validation.ValidOtpCode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpVerifyRequest {

    @NotBlank(message = "Email cannot be empty")
    @Email(message = "Email format is invalid. Use example: user@email.com")
    private String email;

    @NotBlank(message = "OTP code cannot be empty")
    @ValidOtpCode
    private String otpCode;
}
