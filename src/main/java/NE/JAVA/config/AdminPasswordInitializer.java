package NE.JAVA.config;

import NE.JAVA.repository.UserRepository;
import NE.JAVA.util.AppConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminPasswordInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        userRepository.findByEmail(AppConstants.DEFAULT_ADMIN_EMAIL).ifPresent(admin -> {
            if (admin.getFirstName() == null) {
                admin.setFirstName("Ange");
                admin.setLastName("Gaby");
            }
            if (!isBcryptHash(admin.getPassword())
                    || !passwordEncoder.matches(AppConstants.DEFAULT_ADMIN_PASSWORD, admin.getPassword())) {
                admin.setPassword(passwordEncoder.encode(AppConstants.DEFAULT_ADMIN_PASSWORD));
            }
            admin.setMustChangePassword(false);
            admin.setAccountLocked(false);
            userRepository.save(admin);
        });
    }

    private boolean isBcryptHash(String password) {
        return password != null && (password.startsWith("$2a$") || password.startsWith("$2b$") || password.startsWith("$2y$"));
    }
}
