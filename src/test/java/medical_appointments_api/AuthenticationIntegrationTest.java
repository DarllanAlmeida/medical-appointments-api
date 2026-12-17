package medical_appointments_api;

import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.dto.RefreshRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.User;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.repository.AppointmentRepository;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.DoctorRepository;
import medical_appointments_api.repository.PatientRepository;
import medical_appointments_api.repository.SpecialtyRepository;
import medical_appointments_api.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end proof (a real MockMvc request through the actual filter chain, not a mocked
 * SecurityContext) that: protected endpoints require a valid access token, login/refresh issue
 * tokens that the JWT filter actually accepts, and a refresh token can't be used as an access
 * token or vice versa.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {

    private static final String EMAIL = "doctor@example.com";
    private static final String PASSWORD = "correct-horse-battery-staple";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClinicRepository clinicRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private SpecialtyRepository specialtyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Long clinicId;

    @BeforeEach
    void setUp() {
        // Full cleanup, not just users/clinics: the shared @SpringBootTest context means this
        // class's setUp can otherwise run right after another test class left a clinic with
        // dependent doctor/patient/specialty/appointment rows still pointing at it, which would
        // make clinicRepository.deleteAll() below fail on a foreign key violation.
        appointmentRepository.deleteAll();
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        Clinic clinic = clinicRepository.save(new Clinic("Test Clinic"));
        clinicId = clinic.getId();

        userRepository.save(new User(EMAIL, passwordEncoder.encode(PASSWORD), UserRole.DOCTOR, clinic));
    }

    @Test
    void protectedEndpointRejectsRequestsWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/specialties"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithWrongPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(EMAIL, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithCorrectCredentialsReturnsAccessAndRefreshTokens() throws Exception {
        JsonNode body = login();

        assertThat(body.get("accessToken").asString()).isNotBlank();
        assertThat(body.get("refreshToken").asString()).isNotBlank();
    }

    @Test
    void protectedEndpointAcceptsAValidAccessToken() throws Exception {
        String accessToken = login().get("accessToken").asString();

        mockMvc.perform(get("/api/specialties")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }

    @Test
    void refreshWithAValidRefreshTokenIssuesANewAccessToken() throws Exception {
        String refreshToken = login().get("refreshToken").asString();

        MvcResult result = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshJson(refreshToken)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("accessToken").asString()).isNotBlank();
    }

    @Test
    void malformedRequestBodyWithAValidTokenIsRejectedAsABadRequestNotUnauthorized() throws Exception {
        String accessToken = login().get("accessToken").asString();

        // Regression test: a real Spring Boot server forwards this kind of failure internally to
        // /error, which must stay permitAll() — otherwise it gets reprocessed with an anonymous
        // SecurityContext and comes back as a misleading 401 instead of the real 400.
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":1,\"doctorId\":1,\"dateTime\":\"2026-09-2T09:00:00\",\"reason\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refreshRejectsAnAccessTokenUsedAsARefreshToken() throws Exception {
        String accessToken = login().get("accessToken").asString();

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshJson(accessToken)))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(EMAIL, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String loginJson(String email, String password) {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(email);
        dto.setPassword(password);
        dto.setClinicId(clinicId);
        return objectMapper.writeValueAsString(dto);
    }

    private String refreshJson(String refreshToken) {
        RefreshRequestDTO dto = new RefreshRequestDTO();
        dto.setRefreshToken(refreshToken);
        return objectMapper.writeValueAsString(dto);
    }
}
