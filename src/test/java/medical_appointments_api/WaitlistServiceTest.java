package medical_appointments_api;

import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.Specialty;
import medical_appointments_api.entity.User;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.entity.WaitlistEntry;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Service-level behaviour of the waitlist feature, driven through the real HTTP stack (this
 * codebase has no isolated/mocked service tests anywhere - every module is tested the same way,
 * through MockMvc against a real Spring context and H2 database, so this follows suit):
 * - A valid entry is created and its response mirrors what was requested.
 * - Each required field (patientId, doctorId, reason, preferredDate) is independently enforced by
 *   bean validation with the message defined on CreateWaitlistEntryRequestDTO.
 * - A patientId/doctorId that doesn't exist in the caller's clinic comes back as 404, exactly like
 *   AppointmentService does for the same kind of reference.
 * - clinicId is taken only from the caller's token: an entry created under Clinic A is invisible
 *   to Clinic B, and Clinic A can't reference Clinic B's patient/doctor at all.
 */
@SpringBootTest
@AutoConfigureMockMvc
class WaitlistServiceTest {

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

    private Clinic clinicA;
    private Clinic clinicB;
    private Doctor doctorA;
    private Doctor doctorB;
    private Patient patientA;
    private Patient patientB;
    private String tokenA;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        waitlistEntryRepository.deleteAll();
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        clinicA = clinicRepository.save(new Clinic("Waitlist Clinic A"));
        clinicB = clinicRepository.save(new Clinic("Waitlist Clinic B"));

        Specialty specialtyA = specialtyRepository.save(new Specialty("General", "General practice", clinicA));
        Specialty specialtyB = specialtyRepository.save(new Specialty("General", "General practice", clinicB));

        doctorA = doctorRepository.save(new Doctor("Doc", "A", "doc.a@waitlist.test", specialtyA, clinicA));
        doctorB = doctorRepository.save(new Doctor("Doc", "B", "doc.b@waitlist.test", specialtyB, clinicB));

        patientA = patientRepository.save(new Patient("Pat", "A", "pat.a@waitlist.test", "111", clinicA));
        patientB = patientRepository.save(new Patient("Pat", "B", "pat.b@waitlist.test", "222", clinicB));

        userRepository.save(new User("admin@waitlist.test", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, clinicA));

        tokenA = login("admin@waitlist.test", clinicA.getId());
    }

    // --- Creating a valid entry ---------------------------------------------------------------

    @Test
    void createsAWaitlistEntryAndReturnsItsFields() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientA.getId(), doctorA.getId(), "No slots this week", "2026-12-15")))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("id").asLong()).isPositive();
        assertThat(body.get("patientId").asLong()).isEqualTo(patientA.getId());
        assertThat(body.get("doctorId").asLong()).isEqualTo(doctorA.getId());
        assertThat(body.get("reason").asString()).isEqualTo("No slots this week");
        assertThat(body.get("preferredDate").asString()).isEqualTo("2026-12-15");
        assertThat(body.get("createdAt").asString()).isNotBlank();

        assertThat(waitlistEntryRepository.findAll()).hasSize(1);
    }

    // --- Required-field validation -----------------------------------------------------------

    @Test
    void missingPatientIdIsRejectedWithItsFieldMessage() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":" + doctorA.getId()
                                + ",\"reason\":\"x\",\"preferredDate\":\"2026-12-15\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.patientId").value("El paciente es obligatorio"));
    }

    @Test
    void missingDoctorIdIsRejectedWithItsFieldMessage() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientA.getId()
                                + ",\"reason\":\"x\",\"preferredDate\":\"2026-12-15\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.doctorId").value("El doctor es obligatorio"));
    }

    @Test
    void blankReasonIsRejectedWithItsFieldMessage() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientA.getId() + ",\"doctorId\":" + doctorA.getId()
                                + ",\"reason\":\"\",\"preferredDate\":\"2026-12-15\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reason").value("El motivo es obligatorio"));
    }

    @Test
    void missingPreferredDateIsRejectedWithItsFieldMessage() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientA.getId() + ",\"doctorId\":" + doctorA.getId()
                                + ",\"reason\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.preferredDate").value("La fecha preferida es obligatoria"));

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    // --- Nonexistent references --------------------------------------------------------------

    @Test
    void referencingAPatientIdThatDoesNotExistReturns404() throws Exception {
        long missingPatientId = patientA.getId() + patientB.getId() + 1000;

        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(missingPatientId, doctorA.getId(), "x", "2026-12-15")))
                .andExpect(status().isNotFound());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    @Test
    void referencingADoctorIdThatDoesNotExistReturns404() throws Exception {
        long missingDoctorId = doctorA.getId() + doctorB.getId() + 1000;

        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientA.getId(), missingDoctorId, "x", "2026-12-15")))
                .andExpect(status().isNotFound());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    // --- Multi-tenancy: clinicId comes only from the token, never the request body ------------

    @Test
    void anEntryIsOnlyEverCreatedUnderTheCallersOwnClinic() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientA.getId(), doctorA.getId(), "x", "2026-12-15")))
                .andExpect(status().isCreated());

        WaitlistEntry saved = waitlistEntryRepository.findAll().get(0);
        assertThat(saved.getClinic().getId()).isEqualTo(clinicA.getId());
    }

    @Test
    void cannotReferenceAnotherClinicsPatientEvenIfTheIdExists() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientB.getId(), doctorA.getId(), "cross-tenant", "2026-12-15")))
                .andExpect(status().isNotFound());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    @Test
    void cannotReferenceAnotherClinicsDoctorEvenIfTheIdExists() throws Exception {
        mockMvc.perform(post("/api/waitlist")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientA.getId(), doctorB.getId(), "cross-tenant", "2026-12-15")))
                .andExpect(status().isNotFound());

        assertThat(waitlistEntryRepository.findAll()).isEmpty();
    }

    private String createJson(Long patientId, Long doctorId, String reason, String preferredDate) {
        return "{\"patientId\":" + patientId + ",\"doctorId\":" + doctorId
                + ",\"reason\":\"" + reason + "\",\"preferredDate\":\"" + preferredDate + "\"}";
    }

    private String login(String email, Long clinicId) throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(email);
        dto.setPassword(PASSWORD);
        dto.setClinicId(clinicId);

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
