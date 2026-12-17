package medical_appointments_api.security;

import medical_appointments_api.dto.LoginRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies /api/auth/login's brute-force protection with its own low, real limit — kept separate
 * from the rest of the suite (which raises the limit to a value high enough to never trip) so
 * this is the only test actually exercising the 429 path. A distinct capacity/window in
 * `properties` gives this test its own Spring context, so its counters don't leak into (or get
 * polluted by) any other test class.
 */
@SpringBootTest(properties = {
        "security.rate-limit.login.capacity=3",
        "security.rate-limit.login.window-minutes=1"
})
@AutoConfigureMockMvc
class LoginRateLimitingFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void loginAttemptsBeyondTheLimitAreRejectedWith429() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson("bruteforce@rbac.test", "wrong-password-" + i)))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("bruteforce@rbac.test", "yet-another-guess")))
                .andExpect(status().is(429));
    }

    @Test
    void theLimitIsKeyedPerEmailNotJustPerIp() throws Exception {
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson("victim-a@rbac.test", "wrong-password-" + i)))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("victim-a@rbac.test", "one-more")))
                .andExpect(status().is(429));

        // A different email from the same IP still has its own, unspent quota.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("victim-b@rbac.test", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    private String loginJson(String email, String password) {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(email);
        dto.setPassword(password);
        dto.setClinicId(1L);
        return objectMapper.writeValueAsString(dto);
    }
}
