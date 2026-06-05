package NE.JAVA.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Set;

@Data
@Builder
public class AuthResponse {
    private String token;
    private String type;
    private Long userId;
    private String fullName;
    private String email;
    private Set<String> roles;
    private boolean mustChangePassword;
}
