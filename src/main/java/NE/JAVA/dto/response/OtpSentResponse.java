package NE.JAVA.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class OtpSentResponse {
    private String email;
    private String message;
    private LocalDateTime expiresAt;
}
