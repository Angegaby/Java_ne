package NE.JAVA.service;

import NE.JAVA.dto.request.CustomerRegisterRequest;
import NE.JAVA.dto.request.OtpVerifyRequest;
import NE.JAVA.dto.request.SignupRequest;
import NE.JAVA.dto.response.AuthResponse;
import NE.JAVA.dto.response.OtpSentResponse;
import NE.JAVA.entity.Customer;
import NE.JAVA.entity.OtpVerification;
import NE.JAVA.entity.Role;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.CustomerStatus;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.RoleName;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.CustomerRepository;
import NE.JAVA.repository.OtpVerificationRepository;
import NE.JAVA.repository.RoleRepository;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.security.CustomUserDetails;
import NE.JAVA.security.JwtTokenProvider;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.OtpGenerator;
import NE.JAVA.util.ValidationUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomerRegistrationService {

    private final OtpVerificationRepository otpVerificationRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailNotificationService mailNotificationService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogService auditLogService;

    @Value("${app.otp.expiration-minutes:10}")
    private int otpExpirationMinutes;

    @Transactional
    public OtpSentResponse signup(SignupRequest request) {
        CustomerRegisterRequest mapped = new CustomerRegisterRequest();
        mapped.setFirstName(request.getFirstName());
        mapped.setLastName(request.getLastName());
        mapped.setNationalId(request.getNationalId());
        mapped.setEmail(request.getEmail());
        mapped.setPhoneNumber(request.getPhoneNumber());
        mapped.setAddress(request.getAddress());
        mapped.setDateOfBirth(request.getDateOfBirth());
        mapped.setPassword(request.getPassword());
        return initiateRegistration(mapped);
    }

    @Transactional
    public OtpSentResponse initiateRegistration(CustomerRegisterRequest request) {
        validateUniqueCustomerData(request, null);
        ValidationUtils.validateAge(request.getDateOfBirth());

        otpVerificationRepository.invalidatePreviousOtps(request.getEmail());

        String otpCode = OtpGenerator.generate(6);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);

        OtpVerification otp = OtpVerification.builder()
                .email(request.getEmail())
                .otpCode(otpCode)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .nationalId(request.getNationalId())
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .dateOfBirth(request.getDateOfBirth())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .purpose("CUSTOMER_REGISTRATION")
                .expiresAt(expiresAt)
                .verified(false)
                .createdAt(LocalDateTime.now())
                .build();
        otpVerificationRepository.save(otp);

        mailNotificationService.sendOtpEmail(request.getEmail(), request.getFullName(), otpCode, otpExpirationMinutes);
        auditLogService.log(null, AuditAction.CREATE, "OTP sent for customer signup: " + request.getEmail());

        return OtpSentResponse.builder()
                .email(request.getEmail())
                .message("OTP sent to your email. Please verify to complete registration.")
                .expiresAt(expiresAt)
                .build();
    }

    @Transactional
    public AuthResponse verifyOtpAndRegister(OtpVerifyRequest request) {
        OtpVerification otp = otpVerificationRepository
                .findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("No pending OTP found for this email"));

        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("OTP has expired. Please signup again.");
        }
        if (!otp.getOtpCode().equals(request.getOtpCode())) {
            throw new BadRequestException("Invalid OTP code");
        }

        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new ResourceNotFoundException("Customer role not found"));

        User user = User.builder()
                .firstName(otp.getFirstName())
                .lastName(otp.getLastName())
                .fullName(otp.getFullName())
                .email(otp.getEmail())
                .phoneNumber(otp.getPhoneNumber())
                .password(otp.getPasswordHash())
                .status(RecordStatus.ACTIVE)
                .mustChangePassword(false)
                .accountLocked(false)
                .roles(Set.of(customerRole))
                .build();

        Customer customer = Customer.builder()
                .fullName(otp.getFullName())
                .nationalId(otp.getNationalId())
                .email(otp.getEmail())
                .phoneNumber(otp.getPhoneNumber())
                .address(otp.getAddress())
                .dateOfBirth(otp.getDateOfBirth())
                .status(CustomerStatus.ACTIVE)
                .user(user)
                .build();
        user.setCustomer(customer);

        userRepository.save(user);
        customerRepository.save(customer);

        otp.setVerified(true);
        otpVerificationRepository.save(otp);

        auditLogService.log(user, AuditAction.CREATE, "Customer registered via OTP signup", null,
                "email=" + user.getEmail());

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String token = jwtTokenProvider.generateToken(userDetails);
        return EntityMapper.toAuthResponse(token, user);
    }

    private void validateUniqueCustomerData(CustomerRegisterRequest request, Long excludeCustomerId) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered");
        }
        boolean nationalIdExists = excludeCustomerId == null
                ? customerRepository.existsByNationalId(request.getNationalId())
                : customerRepository.existsByNationalIdAndIdNot(request.getNationalId(), excludeCustomerId);
        boolean emailExists = excludeCustomerId == null
                ? customerRepository.existsByEmail(request.getEmail())
                : customerRepository.existsByEmailAndIdNot(request.getEmail(), excludeCustomerId);
        boolean phoneExists = excludeCustomerId == null
                ? customerRepository.existsByPhoneNumber(request.getPhoneNumber())
                : customerRepository.existsByPhoneNumberAndIdNot(request.getPhoneNumber(), excludeCustomerId);

        if (nationalIdExists) {
            throw new DuplicateResourceException("Customer with national ID already exists");
        }
        if (emailExists) {
            throw new DuplicateResourceException("Customer with email already exists");
        }
        if (phoneExists) {
            throw new DuplicateResourceException("Customer with phone number already exists");
        }
    }
}
