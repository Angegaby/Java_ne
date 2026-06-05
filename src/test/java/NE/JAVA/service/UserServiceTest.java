package NE.JAVA.service;

import NE.JAVA.dto.request.UserRequest;
import NE.JAVA.entity.Role;
import NE.JAVA.entity.User;
import NE.JAVA.enums.RecordStatus;
import NE.JAVA.enums.RoleName;
import NE.JAVA.repository.RoleRepository;
import NE.JAVA.repository.UserRepository;
import NE.JAVA.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogService auditLogService;
    @Mock private MailNotificationService mailNotificationService;

    @InjectMocks private UserService userService;

    @BeforeEach
    void setUp() {
        User admin = User.builder().id(1L).email("angegaby200@gmail.com").roles(Set.of()).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CustomUserDetails(admin), null, Set.of()));
    }

    @Test
    void createStaff_sendsWelcomeEmailWithTempPassword() {
        UserRequest request = new UserRequest();
        request.setFirstName("Jean");
        request.setLastName("Operator");
        request.setEmail("operator@utility.rw");
        request.setPhoneNumber("0788111111");
        request.setStatus(RecordStatus.ACTIVE);
        request.setRoles(Set.of(RoleName.ROLE_OPERATOR));

        when(userRepository.existsByEmail("operator@utility.rw")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_OPERATOR))
                .thenReturn(Optional.of(Role.builder().name(RoleName.ROLE_OPERATOR).build()));
        when(passwordEncoder.encode(any())).thenReturn("encoded");
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        userService.create(request);

        verify(mailNotificationService).sendStaffWelcomeEmail(
                eq("operator@utility.rw"), eq("Jean Operator"), anyString(), eq("ROLE_OPERATOR"));
        verify(userRepository).save(argThat(u -> Boolean.TRUE.equals(u.getMustChangePassword())));
    }
}
