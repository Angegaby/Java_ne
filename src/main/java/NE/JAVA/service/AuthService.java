package NE.JAVA.service;

import NE.JAVA.dto.request.ChangePasswordRequest;
import NE.JAVA.dto.request.LoginRequest;
import NE.JAVA.dto.response.AuthResponse;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.UnauthorizedException;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.security.CustomUserDetails;
import NE.JAVA.security.JwtTokenProvider;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (user.getStatus() != RecordStatus.ACTIVE) {
            throw new UnauthorizedException("Account is disabled");
        }
        if (Boolean.TRUE.equals(user.getAccountLocked())) {
            throw new UnauthorizedException("Account is locked");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            user = userDetails.getUser();
        } catch (BadCredentialsException ex) {
            throw new UnauthorizedException("Invalid email or password");
        }

        auditLogService.log(user, AuditAction.LOGIN, "User login: " + user.getEmail());
        String token = jwtTokenProvider.generateToken(new CustomUserDetails(user));
        return EntityMapper.toAuthResponse(token, user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = SecurityUtils.getCurrentUser();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from current password");
        }
        String oldFlag = String.valueOf(user.getMustChangePassword());
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);
        auditLogService.log(user, AuditAction.UPDATE, "Password changed",
                "mustChangePassword=" + oldFlag, "mustChangePassword=false");
    }
}
