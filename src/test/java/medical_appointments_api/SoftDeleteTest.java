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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Doctor/Patient/Specialty all have an `active` flag that used to be dead weight: nothing set it
 * to false, and nothing filtered on it. This proves DELETE on each of those three now soft-deletes
 * (active=false, row kept - they're referenced by historical appointments) instead of physically
 * removing the row, that a soft-deleted resource disappears from its normal listing, and that it
 * stays reachable by id (active=false in the response) so appointment history keeps making sense.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SoftDeleteTest {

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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Clinic clinic;
    private Specialty specialty;
    private Doctor doctor;
    private Patient patient;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        clinic = clinicRepository.save(new Clinic("Soft Delete Test Clinic"));
        specialty = specialtyRepository.save(new Specialty("General", "General practice", clinic));
        doctor = doctorRepository.save(new Doctor("Doc", "One", "doc@softdelete.test", specialty, clinic));
        patient = patientRepository.save(new Patient("Pat", "One", "pat@softdelete.test", "111", clinic));

        // Historical appointment linking doctor and patient - the reason a hard delete would be
        // unsafe for either of them.
        appointmentRepository.save(new Appointment(patient, doctor, LocalDateTime.of(2026, 1, 10, 9, 0), "Past visit", clinic));

        userRepository.save(new User("admin@softdelete.test", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, clinic));
        adminToken = login("admin@softdelete.test");
    }

    @Test
    void deletingASpecialtyDeactivatesItRatherThanRemovingTheRow() throws Exception {
        mockMvc.perform(delete("/api/specialties/" + specialty.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertThat(specialtyRepository.findById(specialty.getId())).isPresent();
        assertThat(specialtyRepository.findById(specialty.getId()).get().isActive()).isFalse();

        assertThat(idsFrom(mockMvc.perform(get("/api/specialties").header("Authorization", bearer(adminToken)))
                        .andExpect(status().isOk())
                        .andReturn()))
                .doesNotContain(specialty.getId());

        MvcResult byId = mockMvc.perform(get("/api/specialties/" + specialty.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(byId.getResponse().getContentAsString()).get("active").asBoolean()).isFalse();
    }

    @Test
    void deletingADoctorDeactivatesItRatherThanRemovingTheRow() throws Exception {
        mockMvc.perform(delete("/api/doctors/" + doctor.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertThat(doctorRepository.findById(doctor.getId())).isPresent();
        assertThat(doctorRepository.findById(doctor.getId()).get().isActive()).isFalse();

        assertThat(idsFrom(mockMvc.perform(get("/api/doctors").header("Authorization", bearer(adminToken)))
                        .andExpect(status().isOk())
                        .andReturn()))
                .doesNotContain(doctor.getId());

        MvcResult byId = mockMvc.perform(get("/api/doctors/" + doctor.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(byId.getResponse().getContentAsString()).get("active").asBoolean()).isFalse();

        // The historical appointment referencing this now-inactive doctor is untouched.
        assertThat(appointmentRepository.findAllByClinicId(clinic.getId())).hasSize(1);
    }

    @Test
    void deletingAPatientDeactivatesItRatherThanRemovingTheRow() throws Exception {
        mockMvc.perform(delete("/api/patients/" + patient.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertThat(patientRepository.findById(patient.getId())).isPresent();
        assertThat(patientRepository.findById(patient.getId()).get().isActive()).isFalse();

        assertThat(idsFrom(mockMvc.perform(get("/api/patients").header("Authorization", bearer(adminToken)))
                        .andExpect(status().isOk())
                        .andReturn()))
                .doesNotContain(patient.getId());

        MvcResult byId = mockMvc.perform(get("/api/patients/" + patient.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(byId.getResponse().getContentAsString()).get("active").asBoolean()).isFalse();

        assertThat(appointmentRepository.findAllByClinicId(clinic.getId())).hasSize(1);
    }

    private List<Long> idsFrom(MvcResult result) throws Exception {
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        List<Long> ids = new ArrayList<>();
        body.forEach(node -> ids.add(node.get("id").asLong()));
        return ids;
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
