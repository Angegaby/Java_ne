package NE.JAVA.dto.response;

import NE.JAVA.enums.RecordStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
public class UserResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phoneNumber;
    private RecordStatus status;
    private boolean mustChangePassword;
    private boolean accountLocked;
    private Set<String> roles;
    private LocalDateTime createdAt;
}
