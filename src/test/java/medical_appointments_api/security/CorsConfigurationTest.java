package medical_appointments_api.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Proves CORS is an explicit allow-list (app.cors.allowed-origins, defaulting to the Angular dev
 * server at localhost:4200 - see src/test/resources/application.properties), never "*": a
 * preflight from the allowed origin gets it echoed back, one from anywhere else gets no
 * Access-Control-Allow-Origin header at all (the browser then blocks the response client-side).
 */
@SpringBootTest
@AutoConfigureMockMvc
class CorsConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void preflightFromTheConfiguredFrontendOriginIsAllowed() throws Exception {
        mockMvc.perform(options("/api/patients")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    void preflightFromAnUnlistedOriginGetsNoCorsHeader() throws Exception {
        mockMvc.perform(options("/api/patients")
                        .header(HttpHeaders.ORIGIN, "https://not-allowed.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }
}
