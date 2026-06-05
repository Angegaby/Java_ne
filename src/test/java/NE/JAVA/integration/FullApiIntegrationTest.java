package NE.JAVA.integration;

import NE.JAVA.repository.OtpVerificationRepository;
import NE.JAVA.util.AppConstants;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end API smoke test: every controller endpoint + key validations.
 * Runs against Testcontainers PostgreSQL (same as CI / mvn test).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class FullApiIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("utility_billing_integration")
            .withUsername("postgres")
            .withPassword("postgres");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private OtpVerificationRepository otpVerificationRepository;

    private static final String STAFF_PASSWORD = "Hello@2026";
    private static final String CUSTOMER_PASSWORD = "Customer@123";

    @Test
    @DisplayName("Full API flow: all endpoints and validations")
    void fullApiFlow() throws Exception {
        String adminToken = login(AppConstants.DEFAULT_ADMIN_EMAIL, AppConstants.DEFAULT_ADMIN_PASSWORD);
        assertNotNull(adminToken);

        // --- Auth validations ---
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"wrong@test.rw\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"A","lastName":"B","nationalId":"ABC","email":"bad",
                                "phoneNumber":"078ABC1234","address":"Kigali","dateOfBirth":"2000-01-01",
                                "password":"weak"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isForbidden());

        // --- Staff creation ---
        String operatorEmail = "operator-int@test.rw";
        String financeEmail = "finance-int@test.rw";
        createStaff(adminToken, operatorEmail, "ROLE_OPERATOR", "0788111001");
        createStaff(adminToken, financeEmail, "ROLE_FINANCE", "0788222002");

        String operatorToken = login(operatorEmail, STAFF_PASSWORD);
        String financeToken = login(financeEmail, STAFF_PASSWORD);

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"X\",\"lastName\":\"Y\",\"email\":\"x@test.rw\","
                                + "\"phoneNumber\":\"0788333003\",\"status\":\"ACTIVE\","
                                + "\"roles\":[\"ROLE_FINANCE\"],\"password\":\"" + STAFF_PASSWORD + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Blocked","lastName":"Create","email":"blocked@test.rw",
                                "phoneNumber":"0788444004","status":"ACTIVE","roles":["ROLE_FINANCE"],
                                "password":"%s"}
                                """.formatted(STAFF_PASSWORD)))
                .andExpect(status().isForbidden());

        // --- Users endpoints ---
        mockMvc.perform(get("/api/v1/users?page=0&size=20").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/users/operators?page=0&size=20").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/finance?page=0&size=20").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        Long operatorUserId = readLong(authGet("/api/v1/users/operators?page=0&size=20", adminToken), "data.content[0].id");

        mockMvc.perform(get("/api/v1/users/" + operatorUserId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        // --- Customer OTP signup ---
        String signupEmail = "customer-int@test.rw";
        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alice","lastName":"Test","nationalId":"1199880012345602",
                                "email":"%s","phoneNumber":"0788123402","address":"Kigali",
                                "dateOfBirth":"2000-05-15","password":"%s"}
                                """.formatted(signupEmail, CUSTOMER_PASSWORD)))
                .andExpect(status().isOk());

        String otp = otpVerificationRepository.findTopByEmailAndVerifiedFalseOrderByCreatedAtDesc(signupEmail)
                .orElseThrow().getOtpCode();

        MvcResult verifyResult = mockMvc.perform(post("/api/v1/auth/customer/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"otpCode\":\"%s\"}".formatted(signupEmail, otp)))
                .andExpect(status().isOk())
                .andReturn();
        String customerToken = readString(verifyResult, "data.token");

        mockMvc.perform(post("/api/v1/auth/customer/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Dup","lastName":"User","nationalId":"1199880012345602",
                                "email":"dup@test.rw","phoneNumber":"0788123499","address":"Kigali",
                                "dateOfBirth":"2000-01-01","password":"%s"}
                                """.formatted(CUSTOMER_PASSWORD)))
                .andExpect(status().isBadRequest());

        // --- Operator creates customer (validation) ---
        mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Bad","nationalId":"LETTERS","email":"bad@test.rw",
                                "phoneNumber":"078ABC1234","address":"Kigali","dateOfBirth":"2000-01-01",
                                "status":"ACTIVE"}
                                """))
                .andExpect(status().isBadRequest());

        MvcResult customerResult = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Jean Customer","nationalId":"1199880012345601",
                                "email":"jean-customer@test.rw","phoneNumber":"0788123401",
                                "address":"Kigali","dateOfBirth":"1995-03-10","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long customerId = readLong(customerResult, "data.id");

        mockMvc.perform(get("/api/v1/customers/" + customerId).header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/customers?page=0&size=20&keyword=Jean")
                        .header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/customers?page=0&size=20")
                        .header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk());

        // --- Tariffs ---
        mockMvc.perform(get("/api/v1/tariffs?page=0&size=20").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(8));

        mockMvc.perform(get("/api/v1/tariffs/1").header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tariffs")
                        .header("Authorization", bearer(financeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tariffBody("WATER", "FLAT", "2020-01-01", null, null)))
                .andExpect(status().isForbidden());

        String monthStart = LocalDate.now().withDayOfMonth(1).toString();
        mockMvc.perform(post("/api/v1/tariffs")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tariffBody("WATER", "FLAT", "2020-01-01", null, null)))
                .andExpect(status().isBadRequest());

        MvcResult newTariff = mockMvc.perform(post("/api/v1/tariffs")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tariffBody("WATER", "FLAT", monthStart, null, null)))
                .andExpect(status().isOk())
                .andReturn();
        long newTariffId = readLong(newTariff, "data.id");

        mockMvc.perform(put("/api/v1/tariffs/" + newTariffId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tariffBody("WATER", "FLAT", monthStart, null, null).replace("550", "575")))
                .andExpect(status().isOk());

        // --- Meter ---
        MvcResult meterResult = mockMvc.perform(post("/api/v1/meters")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"meterNumber":"WM-99001","meterType":"WATER",
                                "installationDate":"2026-01-15","status":"ACTIVE"}
                                """.formatted(customerId)))
                .andExpect(status().isOk())
                .andReturn();
        long meterId = readLong(meterResult, "data.id");

        mockMvc.perform(post("/api/v1/meters")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"meterNumber":"WM-99001","meterType":"WATER",
                                "installationDate":"2026-06-01","status":"ACTIVE"}
                                """.formatted(customerId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/meters/" + meterId).header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/meters?page=0&size=20").header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/meters/" + meterId)
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":%d,"meterNumber":"WM-99001","meterType":"WATER",
                                "installationDate":"2026-01-15","status":"ACTIVE"}
                                """.formatted(customerId)))
                .andExpect(status().isOk());

        // --- Meter reading + bill ---
        mockMvc.perform(post("/api/v1/meter-readings")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"meterId":%d,"previousReading":100,"currentReading":90,
                                "readingDate":"2026-06-01","billingMonth":6,"billingYear":2026}
                                """.formatted(meterId)))
                .andExpect(status().isBadRequest());

        MvcResult readingResult = mockMvc.perform(post("/api/v1/meter-readings")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"meterId":%d,"previousReading":100,"currentReading":125,
                                "readingDate":"2026-06-01","billingMonth":6,"billingYear":2026}
                                """.formatted(meterId)))
                .andExpect(status().isOk())
                .andReturn();
        long readingId = readLong(readingResult, "data.reading.id");
        long billId = readLong(readingResult, "data.bill.id");

        mockMvc.perform(get("/api/v1/meter-readings/" + readingId).header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/meter-readings?page=0&size=20&meterId=" + meterId)
                        .header("Authorization", bearer(operatorToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/bills/" + billId).header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNPAID"));

        mockMvc.perform(get("/api/v1/bills?page=0&size=20").header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", bearer(financeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(billId, "1000", "PAY-BEFORE-APPROVE")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/bills/" + billId + "/approve")
                        .header("Authorization", bearer(operatorToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/bills/" + billId + "/approve")
                        .header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(patch("/api/v1/bills/" + billId + "/approve")
                        .header("Authorization", bearer(financeToken)))
                .andExpect(status().isBadRequest());

        BigDecimal outstanding = new BigDecimal(readString(
                authGet("/api/v1/bills/" + billId, financeToken), "data.outstandingBalance"));

        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", bearer(financeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(billId, outstanding.add(BigDecimal.ONE).toPlainString(), "OVERPAY-1")))
                .andExpect(status().isBadRequest());

        MvcResult paymentResult = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", bearer(financeToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentBody(billId, outstanding.toPlainString(), "PAY-INT-001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.billStatus").value("PAID"))
                .andReturn();
        long paymentId = readLong(paymentResult, "data.id");

        mockMvc.perform(get("/api/v1/payments/" + paymentId).header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/payments?page=0&size=20").header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/payments?page=0&size=20&keyword=PAY-INT")
                        .header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        // --- Notifications ---
        mockMvc.perform(get("/api/v1/notifications?page=0&size=20").header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        Long notificationId = readLong(authGet("/api/v1/notifications?page=0&size=20", financeToken), "data.content[0].id");
        assertNotNull(notificationId);
        mockMvc.perform(get("/api/v1/notifications/" + notificationId)
                        .header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        // --- Customer delete rules ---
        mockMvc.perform(delete("/api/v1/customers/" + customerId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());

        MvcResult deletableCustomer = mockMvc.perform(post("/api/v1/customers")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"No Meter","nationalId":"1199880012345603",
                                "email":"no-meter@test.rw","phoneNumber":"0788123403",
                                "address":"Kigali","dateOfBirth":"1990-01-01","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long deletableId = readLong(deletableCustomer, "data.id");

        mockMvc.perform(delete("/api/v1/customers/" + deletableId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/notifications/" + notificationId + "/send")
                        .header("Authorization", bearer(financeToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/bills/generate")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"meterReadingId":%d,"billingMonth":6,"billingYear":2026}
                                """.formatted(readingId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/users/" + operatorUserId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Jean","lastName":"Operator","email":"operator-int@test.rw",
                                "phoneNumber":"0788111001","status":"ACTIVE","roles":["ROLE_OPERATOR"],
                                "password":"%s"}
                                """.formatted(STAFF_PASSWORD)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", bearer(operatorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"%s","newPassword":"Operator@2026"}
                                """.formatted(STAFF_PASSWORD)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/meters/" + meterId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());

        // --- Bad sort ---
        mockMvc.perform(get("/api/v1/customers?page=0&size=20&sort=notAField")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());

        // --- Actuator health ---
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    private void createStaff(String adminToken, String email, String role, String phone) throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Staff","lastName":"User","email":"%s",
                                "phoneNumber":"%s","status":"ACTIVE","roles":["%s"],
                                "password":"%s"}
                                """.formatted(email, phone, role, STAFF_PASSWORD)))
                .andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return readString(result, "data.token");
    }

    private MvcResult authGet(String url, String token) throws Exception {
        return mockMvc.perform(get(url).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String tariffBody(String meterType, String tariffType, String effectiveFrom,
                              String min, String max) {
        String tiers = "";
        if (min != null) {
            tiers = ",\"minConsumption\":" + min + ",\"maxConsumption\":" + max;
        }
        return """
                {"meterType":"%s","tariffType":"%s","pricePerUnit":550%s,
                "fixedCharge":2000,"vatPercentage":18,"penaltyPercentage":5,
                "effectiveFrom":"%s","status":"ACTIVE"}
                """.formatted(meterType, tariffType, tiers, effectiveFrom);
    }

    private String paymentBody(long billId, String amount, String reference) {
        return """
                {"billId":%d,"amountPaid":%s,"paymentMethod":"MOMO",
                "paymentDate":"2026-06-05","referenceNumber":"%s"}
                """.formatted(billId, amount, reference);
    }

    private String readString(MvcResult result, String path) throws Exception {
        return readString(objectMapper.readTree(result.getResponse().getContentAsString()), path);
    }

    private long readLong(MvcResult result, String path) throws Exception {
        return readLong(objectMapper.readTree(result.getResponse().getContentAsString()), path);
    }

    private long readLong(JsonNode root, String path) {
        JsonNode node = root;
        for (String part : path.split("\\.")) {
            if (part.contains("[")) {
                String field = part.substring(0, part.indexOf('['));
                int idx = Integer.parseInt(part.substring(part.indexOf('[') + 1, part.indexOf(']')));
                node = node.get(field).get(idx);
            } else {
                node = node.get(part);
            }
        }
        return node.asLong();
    }

    private String readString(JsonNode root, String path) {
        JsonNode node = root;
        for (String part : path.split("\\.")) {
            if (part.contains("[")) {
                String field = part.substring(0, part.indexOf('['));
                int idx = Integer.parseInt(part.substring(part.indexOf('[') + 1, part.indexOf(']')));
                node = node.get(field).get(idx);
            } else {
                node = node.get(part);
            }
        }
        return node.asText();
    }
}
