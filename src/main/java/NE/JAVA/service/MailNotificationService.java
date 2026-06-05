package NE.JAVA.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${spring.mail.username:noreply@utility.rw}")
    private String fromEmail;

    @Value("${app.system.login-url:http://localhost:8080/swagger-ui.html}")
    private String loginUrl;

    public void send(String to, String subject, String body) {
        if (!mailEnabled) {
            log.info("Mail disabled. To: {} | Subject: {} | Body: {}", to, subject, body);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    public void sendStaffWelcomeEmail(String to, String fullName, String temporaryPassword, String role) {
        String body = """
                Dear %s,

                Your WASAC/REG Utility Billing System account has been created.

                Account Details:
                - Username/Email: %s
                - Temporary Password: %s
                - Assigned Role: %s

                Instructions:
                1. Open the system login page: %s
                2. Sign in using your email and temporary password above.
                3. Change your password after first login for security.

                If you did not expect this email, contact your system administrator.

                Regards,
                Utility Billing System
                """.formatted(fullName, to, temporaryPassword, role, loginUrl);
        send(to, "Your Utility Billing System Account", body);
    }

    public void sendOtpEmail(String to, String fullName, String otpCode, int expiryMinutes) {
        String body = """
                Dear %s,

                Your OTP for customer registration is: %s

                This code expires in %d minutes.
                Do not share this code with anyone.

                If you did not request registration, please ignore this email.

                Regards,
                Utility Billing System
                """.formatted(fullName, otpCode, expiryMinutes);
        send(to, "Your Registration OTP Code", body);
    }
}
