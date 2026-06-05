package NE.JAVA.controller;

import NE.JAVA.config.MethodSecurityConfig;
import NE.JAVA.config.SecurityConfig;
import NE.JAVA.dto.response.AuthResponse;
import NE.JAVA.security.CustomUserDetailsService;
import NE.JAVA.security.JwtAuthenticationFilter;
import NE.JAVA.security.JwtTokenProvider;
import NE.JAVA.service.AuthService;
import NE.JAVA.service.CustomerRegistrationService;
import NE.JAVA.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, CustomerController.class})
@Import({SecurityConfig.class, MethodSecurityConfig.class, JwtAuthenticationFilter.class, JwtTokenProvider.class})
@TestPropertySource(properties = {
        "app.jwt.secret=TestSecretKeyForUtilityBillingSystemMustBeAtLeast256BitsLongForJWT!!",
        "app.jwt.expiration-ms=3600000"
})
class AuthControllerSecurityTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private AuthService authService;
    @MockitoBean private CustomerRegistrationService customerRegistrationService;
    @MockitoBean private CustomerService customerService;
    @MockitoBean private CustomUserDetailsService customUserDetailsService;

    @Test
    void loginEndpoint_isPublic() throws Exception {
        when(authService.login(any())).thenReturn(AuthResponse.builder().token("test-token").type("Bearer").build());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@utility.rw\",\"password\":\"Admin@123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpoint_withoutToken_isRejected() throws Exception {
        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void protectedEndpoint_withAuth_returnsOk() throws Exception {
        when(customerService.search(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk());
    }
}
