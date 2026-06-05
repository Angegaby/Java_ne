package NE.JAVA.service;

import NE.JAVA.dto.request.UserRequest;
import NE.JAVA.dto.response.UserResponse;
import NE.JAVA.entity.Role;
import NE.JAVA.entity.User;
import NE.JAVA.enums.AuditAction;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.RoleName;
import NE.JAVA.exception.BadRequestException;
import NE.JAVA.exception.DuplicateResourceException;
import NE.JAVA.exception.ResourceNotFoundException;
import NE.JAVA.repository.RoleRepository;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.util.EntityMapper;
import NE.JAVA.util.PasswordGenerator;
import NE.JAVA.util.SearchKeywordUtils;
import NE.JAVA.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final MailNotificationService mailNotificationService;

    @Transactional
    public UserResponse create(UserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }
        validateStaffRoles(request.getRoles());
        if (request.getRoles().contains(RoleName.ROLE_ADMIN) && userRepository.countByRole(RoleName.ROLE_ADMIN) > 0) {
            throw new BadRequestException("Only one default admin is allowed in the system");
        }

        String plainPassword = request.getPassword();
        if (plainPassword == null || plainPassword.isBlank()) {
            plainPassword = PasswordGenerator.generateTemporaryPassword(12);
        }

        User user = mapToEntity(new User(), request);
        user.setPassword(passwordEncoder.encode(plainPassword));
        user.setMustChangePassword(true);
        user.setAccountLocked(false);
        userRepository.save(user);

        String roleLabel = request.getRoles().stream().map(RoleName::name).collect(Collectors.joining(", "));
        mailNotificationService.sendStaffWelcomeEmail(
                user.getEmail(), user.getFullName(), plainPassword, roleLabel);

        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.CREATE,
                "Admin created staff user: " + user.getEmail(), null, "roles=" + roleLabel);
        return EntityMapper.toUserResponse(user);
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = getEntity(id);
        if (!user.getEmail().equals(request.getEmail()) && userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }
        validateStaffRoles(request.getRoles());
        String oldEmail = user.getEmail();
        mapToEntity(user, request);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            user.setMustChangePassword(true);
        }
        userRepository.save(user);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.UPDATE,
                "Updated user: " + user.getEmail(), oldEmail, user.getEmail());
        return EntityMapper.toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return EntityMapper.toUserResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> search(String keyword, RecordStatus status, RoleName role,
                                     LocalDateTime from, LocalDateTime to, Pageable pageable) {
        return userRepository.searchUsers(SearchKeywordUtils.normalize(keyword), status, role, from, to, pageable)
                .map(EntityMapper::toUserResponse);
    }

    @Transactional
    public void delete(Long id) {
        User user = getEntity(id);
        if (user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)) {
            throw new BadRequestException("Default admin account cannot be deleted");
        }
        userRepository.delete(user);
        auditLogService.log(SecurityUtils.getCurrentUser(), AuditAction.DELETE, "Deleted user: " + user.getEmail());
    }

    private void validateStaffRoles(Set<RoleName> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new BadRequestException("Role cannot be empty");
        }
        for (RoleName role : roles) {
            if (role == RoleName.ROLE_CUSTOMER) {
                throw new BadRequestException("Customers must signup via /api/v1/auth/signup with OTP verification");
            }
        }
    }

    private User getEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private User mapToEntity(User user, UserRequest request) {
        Set<Role> roleEntities = request.getRoles().stream()
                .map(roleName -> roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName)))
                .collect(Collectors.toSet());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setStatus(request.getStatus());
        user.setRoles(new HashSet<>(roleEntities));
        return user;
    }
}
