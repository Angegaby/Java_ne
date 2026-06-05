package NE.JAVA.controller;

import NE.JAVA.dto.request.ChangePasswordRequest;
import NE.JAVA.dto.request.CustomerRegisterRequest;
import NE.JAVA.dto.request.LoginRequest;
import NE.JAVA.dto.request.OtpVerifyRequest;
import NE.JAVA.dto.request.SignupRequest;
import NE.JAVA.dto.response.ApiResponse;
import NE.JAVA.dto.response.AuthResponse;
import NE.JAVA.dto.response.OtpSentResponse;
import NE.JAVA.service.AuthService;
import NE.JAVA.service.CustomerRegistrationService;
import NE.JAVA.util.AppConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AppConstants.API_V1 + "/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Signup, login, OTP and password APIs")
public class AuthController {

    private final AuthService authService;
    private final CustomerRegistrationService customerRegistrationService;

    @PostMapping("/signup")
    @Operation(summary = "Customer signup step 1 - submit details and receive OTP by email")
    public ResponseEntity<ApiResponse<OtpSentResponse>> signup(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.ok(ApiResponse.success("OTP sent to email. Verify to complete signup.",
                customerRegistrationService.signup(request)));
    }

    @PostMapping("/customer/register")
    @Operation(summary = "Alias for customer signup (same as /signup)")
    public ResponseEntity<ApiResponse<OtpSentResponse>> registerCustomer(
            @Valid @RequestBody CustomerRegisterRequest request) {
        return ResponseEntity.ok(ApiResponse.success("OTP sent to email",
                customerRegistrationService.initiateRegistration(request)));
    }

    @PostMapping("/customer/verify-otp")
    @Operation(summary = "Customer signup step 2 - verify OTP and activate account")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyCustomerOtp(
            @Valid @RequestBody OtpVerifyRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Signup successful",
                customerRegistrationService.verifyOtpAndRegister(request)));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and return JWT token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(request)));
    }

    @PostMapping("/change-password")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Change password (required on first login for staff with temporary password)")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }
}
