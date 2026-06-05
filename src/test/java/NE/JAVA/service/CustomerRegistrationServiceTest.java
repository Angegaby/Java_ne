package NE.JAVA.service;

import NE.JAVA.dto.request.CustomerRegisterRequest;
import NE.JAVA.dto.request.OtpVerifyRequest;
import NE.JAVA.entity.OtpVerification;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.OtpVerificationRepository;
import NE.JAVA.repository.RoleRepository;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerRegistrationServiceTest {

    @Mock private OtpVerificationRepository otpVerificationRepository;
    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private MailNotificationService mailNotificationService;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private AuditLogService auditLogService;

    @InjectMocks private CustomerRegistrationService customerRegistrationService;

    @Test
    void initiateRegistration_sendsOtp() {
        CustomerRegisterRequest request = new CustomerRegisterRequest();
        request.setFirstName("Alice");
        request.setLastName("Uwase");
        request.setNationalId("1199880012345678");
        request.setEmail("alice@test.rw");
        request.setPhoneNumber("0788123456");
        request.setAddress("Kigali");
        request.setDateOfBirth(LocalDate.of(2000, 1, 1));
        request.setPassword("Customer@123");

        when(userRepository.existsByEmail("alice@test.rw")).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("encoded");

        var response = customerRegistrationService.initiateRegistration(request);

        assertEquals("alice@test.rw", response.getEmail());
        verify(mailNotificationService).sendOtpEmail(eq("alice@test.rw"), eq("Alice Uwase"), anyString(), anyInt());
        verify(otpVerificationRepository).save(any(OtpVerification.class));
    }

    @Test
    void verifyOtp_invalidCode_throws() {
        OtpVerifyRequest request = new OtpVerifyRequest();
        request.setEmail("alice@test.rw");
        request.setOtpCode("123456");

        OtpVerification otp = OtpVerification.builder()
                .email("alice@test.rw").otpCode("999999")
                .expiresAt(LocalDateTime.now().plusMinutes(5)).verified(false).build();
        when(otpVerificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc("alice@test.rw"))
                .thenReturn(Optional.of(otp));

        assertThrows(BadRequestException.class, () -> customerRegistrationService.verifyOtpAndRegister(request));
    }
}
