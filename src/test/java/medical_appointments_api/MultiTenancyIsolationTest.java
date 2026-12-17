package medical_appointments_api;

import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.entity.Appointment;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Seeds two clinics with their own specialty/doctor/patient/appointment and proves that a request
 * authenticated as Clinic A can never read or write Clinic B's data through any of the 4 resource
 * endpoints — including that direct by-id access to another clinic's resource comes back as 404
 * (indistinguishable from "doesn't exist"), never 403 (which would confirm the resource exists).
 */
@SpringBootTest
@AutoConfigureMockMvc
class MultiTenancyIsolationTest {

    private static final String SHARED_EMAIL = "admin@shared.test";
    private static final String PASSWORD_A = "PassA-2026!";
    private static final String PASSWORD_B = "PassB-2026!";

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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Clinic clinicA;
    private Clinic clinicB;
    private Specialty specialtyA;
    private Specialty specialtyB;
    private Doctor doctorA;
    private Doctor doctorB;
    private Patient patientA;
    private Patient patientB;
    private Appointment appointmentA;
    private Appointment appointmentB;
    private String tokenA;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        userRepository.deleteAll();
        clinicRepository.deleteAll();

        clinicA = clinicRepository.save(new Clinic("Clinic A"));
        clinicB = clinicRepository.save(new Clinic("Clinic B"));

        specialtyA = specialtyRepository.save(new Specialty("Cardiology", "Clinic A specialty", clinicA));
        specialtyB = specialtyRepository.save(new Specialty("Neurology", "Clinic B specialty", clinicB));

        doctorA = doctorRepository.save(new Doctor("Ana", "Alpha", "ana@a.test", specialtyA, clinicA));
        doctorB = doctorRepository.save(new Doctor("Bob", "Beta", "bob@b.test", specialtyB, clinicB));

        patientA = patientRepository.save(new Patient("PatA", "X", "pata@a.test", "111", clinicA));
        patientB = patientRepository.save(new Patient("PatB", "Y", "patb@b.test", "222", clinicB));

        appointmentA = appointmentRepository.save(
                new Appointment(patientA, doctorA, LocalDateTime.now().plusDays(1), "Checkup A", clinicA));
        appointmentB = appointmentRepository.save(
                new Appointment(patientB, doctorB, LocalDateTime.now().plusDays(2), "Checkup B", clinicB));

        // Same email registered separately in both clinics: proves (email, clinic_id) uniqueness
        // replaced the old global-unique constraint, and that login disambiguates by clinicId.
        userRepository.save(new User(SHARED_EMAIL, passwordEncoder.encode(PASSWORD_A), UserRole.ADMIN, clinicA));
        userRepository.save(new User(SHARED_EMAIL, passwordEncoder.encode(PASSWORD_B), UserRole.ADMIN, clinicB));

        tokenA = login(SHARED_EMAIL, PASSWORD_A, clinicA.getId());
    }

    @Test
    void theSameEmailCanBeARegisteredUserInTwoDifferentClinics() {
        assertThat(userRepository.findByEmailAndClinicId(SHARED_EMAIL, clinicA.getId())).isPresent();
        assertThat(userRepository.findByEmailAndClinicId(SHARED_EMAIL, clinicB.getId())).isPresent();
    }

    @Test
    void listEndpointsOnlyEverReturnTheCallersOwnClinicData() throws Exception {
        assertListOnlyContainsOwnClinic("/api/specialties", specialtyA.getId(), specialtyB.getId());
        assertListOnlyContainsOwnClinic("/api/doctors", doctorA.getId(), doctorB.getId());
        assertListOnlyContainsOwnClinic("/api/patients", patientA.getId(), patientB.getId());
        assertListOnlyContainsOwnClinic("/api/appointments", appointmentA.getId(), appointmentB.getId());
    }

    @Test
    void directIdAccessToAnotherClinicsResourceReturns404NotForbidden() throws Exception {
        mockMvc.perform(get("/api/specialties/" + specialtyB.getId()).header("Authorization", bearer(tokenA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/doctors/" + doctorB.getId()).header("Authorization", bearer(tokenA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/patients/" + patientB.getId()).header("Authorization", bearer(tokenA)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/appointments/" + appointmentB.getId()).header("Authorization", bearer(tokenA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void cannotUpdateOrDeleteAnotherClinicsResource() throws Exception {
        mockMvc.perform(patch("/api/doctors/" + doctorB.getId())
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hacked\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/patients/" + patientB.getId())
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isNotFound());

        assertThat(doctorRepository.findById(doctorB.getId())).get()
                .extracting(Doctor::getName).isEqualTo("Bob");
        assertThat(patientRepository.findById(patientB.getId())).isPresent();
    }

    @Test
    void cannotCreateADoctorReferencingAnotherClinicsSpecialty() throws Exception {
        mockMvc.perform(post("/api/doctors")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"lastName\":\"Doc\",\"email\":\"new.doc@a.test\",\"specialtyId\":"
                                + specialtyB.getId() + "}"))
                .andExpect(status().isNotFound());

        assertThat(doctorRepository.findAllByClinicId(clinicA.getId())).hasSize(1);
    }

    @Test
    void cannotCreateAnAppointmentReferencingAnotherClinicsPatientOrDoctor() throws Exception {
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientB.getId() + ",\"doctorId\":" + doctorA.getId()
                                + ",\"dateTime\":\"2026-12-01T09:00:00\",\"reason\":\"cross-tenant\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientA.getId() + ",\"doctorId\":" + doctorB.getId()
                                + ",\"dateTime\":\"2026-12-02T09:00:00\",\"reason\":\"cross-tenant\"}"))
                .andExpect(status().isNotFound());

        assertThat(appointmentRepository.findAllByClinicId(clinicA.getId())).hasSize(1);
    }

    @Test
    void searchingDoctorsByAnotherClinicsSpecialtyIdNeverReturnsTheOtherClinicsDoctors() {
        assertThat(doctorRepository.findBySpecialtyIdAndClinicId(specialtyB.getId(), clinicA.getId())).isEmpty();
    }

    private void assertListOnlyContainsOwnClinic(String path, Long ownId, Long otherId) throws Exception {
        MvcResult result = mockMvc.perform(get(path).header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        List<Long> ids = new ArrayList<>();
        body.forEach(node -> ids.add(node.get("id").asLong()));

        assertThat(ids).contains(ownId).doesNotContain(otherId);
    }

    private String login(String email, String password, Long clinicId) throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail(email);
        dto.setPassword(password);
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
