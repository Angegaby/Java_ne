package NE.JAVA.dto.response;

import NE.JAVA.enums.CustomerStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class CustomerResponse {
    private Long id;
    private String fullName;
    private String nationalId;
    private String email;
    private String phoneNumber;
    private String address;
    private LocalDate dateOfBirth;
    private CustomerStatus status;
    private Long userId;
    private LocalDateTime createdAt;
}
