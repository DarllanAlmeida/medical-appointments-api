package medical_appointments_api;

import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.Specialty;
import medical_appointments_api.entity.User;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.repository.AppointmentRepository;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.DoctorRepository;
import medical_appointments_api.repository.PatientRepository;
import medical_appointments_api.repository.SpecialtyRepository;
import medical_appointments_api.repository.UserRepository;
import medical_appointments_api.repository.WaitlistEntryRepository;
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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-layer behaviour of /api/waitlist:
 * - POST requires ADMIN or RECEPTIONIST, exactly like /api/appointments - DOCTOR gets 403, an
 *   anonymous request gets 401.
 * - GET has no @PreAuthorize (unlike POST), so it's open to any authenticated role, ADMIN,
 *   RECEPTIONIST or DOCTOR alike; only a missing/invalid token is rejected, with 401.
 * - GET returns every entry for the caller's clinic ordered by createdAt descending (most recent
 *   request first).
 */
@SpringBootTest
@AutoConfigureMockMvc
class WaitlistControllerTest {

    private static final String PASSWORD = "Sup3rSecret!2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClinicRepository clinicRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SpecialtyRepository specialtyRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private WaitlistEntryRepository waitlistEntryRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Clinic clinic;
    private Doctor doctor;
    private Patient patient;

    private String adminToken;
    private String receptionistToken;
    private String doctorToken;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        waitlistEntryRepository.deleteAll();
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        clinic = clinicRepository.save(new Clinic("Waitlist Controller Test Clinic"));
        Specialty specialty = specialtyRepository.save(new Specialty("General", "General practice", clinic));

        doctor = doctorRepository.save(new Doctor("Doc", "One", "doc.one@wlctrl.test", specialty, clinic));
        patient = patientRepository.save(new Patient("Pat", "One", "pat.one@wlctrl.test", "111", clinic));

        userRepository.save(new User("admin@wlctrl.test", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, clinic));
        userRepository.save(new User("reception@wlctrl.test", passwordEncoder.encode(PASSWORD), UserRole.RECEPTIONIST, clinic));

        User doctorUser = new User("doc.one@wlctrl.test", passwordEncoder.encode(PASSWORD), UserRole.DOCTOR, clinic);
        doctorUser.setDoctor(doctor);
        userRepository.save(doctorUser);

        adminToken = login("admin@wlctrl.test");
        receptionistToken = login("reception@wlctrl.test");
        doctorToken = login("doc.one@wlctrl.test");
    }

    // --- POST: success ------------------------------------------------------------------------

    @Test
    void adminCanCreateAWaitlistEntry() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void receptionistCanCreateAWaitlistEntry() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson()))
                .andExpect(status().isCreated());
    }

    // --- POST: invalid body -> 400 -------------------------------------------------------------

    @Test
    void postWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    // --- POST: no auth -> 401 -------------------------------------------------------------------

    @Test
    void postWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson()))
                .andExpect(status().isUnauthorized());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    // --- POST: wrong role -> 403 -----------------------------------------------------------------

    @Test
    void doctorCannotCreateAWaitlistEntry() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(doctorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson()))
                .andExpect(status().isForbidden());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    // --- GET: no auth -> 401 ---------------------------------------------------------------------

    @Test
    void getWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/waitlist"))
                .andExpect(status().isUnauthorized());
    }

    // --- GET: open to every authenticated role, unlike POST -------------------------------------

    @Test
    void everyRoleCanListTheWaitlist() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/waitlist").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/waitlist").header("Authorization", bearer(receptionistToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/waitlist").header("Authorization", bearer(doctorToken)))
                .andExpect(status().isOk());
    }

    // --- GET: returns the clinic's entries, most recent first ------------------------------------

    @Test
    void listsEntriesOrderedByMostRecentFirst() throws Exception {
        createEntry(adminToken, "First request", "2026-12-10");
        createEntry(adminToken, "Second request", "2026-12-11");
        createEntry(adminToken, "Third request", "2026-12-12");

        MvcResult result = mockMvc.perform(get("/api/waitlist").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        List<String> reasons = new ArrayList<>();
        body.forEach(node -> reasons.add(node.get("reason").asString()));

        assertThat(reasons).containsExactly("Third request", "Second request", "First request");
    }

    private void createEntry(String token, String reason, String preferredDate) throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patient.getId() + ",\"doctorId\":" + doctor.getId()
                                + ",\"reason\":\"" + reason + "\",\"preferredDate\":\"" + preferredDate + "\"}"))
                .andExpect(status().isCreated());
    }

    private String createJson() {
        return "{\"patientId\":" + patient.getId() + ",\"doctorId\":" + doctor.getId()
                + ",\"reason\":\"No slots this week\",\"preferredDate\":\"2026-12-15\"}";
    }

    private String login(String email) throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(email);
        dto.setPassword(PASSWORD);
        dto.setClinicId(clinic.getId());

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asString();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
