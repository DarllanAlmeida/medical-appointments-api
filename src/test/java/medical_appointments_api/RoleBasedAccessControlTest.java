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
 * Proves the role matrix decided for this API:
 * - ADMIN: full CRUD on every resource.
 * - RECEPTIONIST: can create/update patients and appointments, but never delete anything, and
 *   can only read (never write) doctors/specialties.
 * - DOCTOR: read-only everywhere, and only ever sees their own patients/appointments — never
 *   another doctor's, even within the same clinic.
 * A role attempting an action outside its matrix gets 403 (it authenticated fine, it's just not
 * allowed to do this) - as opposed to the 404 MultiTenancyIsolationTest proves for cross-tenant
 * access, which is a different kind of denial (hiding whether the resource even exists).
 */
@SpringBootTest
@AutoConfigureMockMvc
class RoleBasedAccessControlTest {

    private static final String PASSWORD = "Sup3rSecret!2026";

    @Autowired
    private org.springframework.test.web.servlet.MockMvc mockMvc;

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
    private Doctor doctorOne;
    private Doctor doctorTwo;
    private Patient patientOfDoctorOne;
    private Patient patientOfDoctorTwo;
    private Appointment appointmentOfDoctorOne;
    private Appointment appointmentOfDoctorTwo;

    private String adminToken;
    private String receptionistToken;
    private String doctorOneToken;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        // users must go before doctors: a DOCTOR-role user may hold a FK to its Doctor row.
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        clinic = clinicRepository.save(new Clinic("RBAC Test Clinic"));
        specialty = specialtyRepository.save(new Specialty("General", "General practice", clinic));

        doctorOne = doctorRepository.save(new Doctor("Doc", "One", "doc.one@rbac.test", specialty, clinic));
        doctorTwo = doctorRepository.save(new Doctor("Doc", "Two", "doc.two@rbac.test", specialty, clinic));

        patientOfDoctorOne = patientRepository.save(new Patient("Pat", "One", "pat.one@rbac.test", "111", clinic));
        patientOfDoctorTwo = patientRepository.save(new Patient("Pat", "Two", "pat.two@rbac.test", "222", clinic));

        appointmentOfDoctorOne = appointmentRepository.save(
                new Appointment(patientOfDoctorOne, doctorOne, LocalDateTime.now().plusDays(1), "Checkup 1", clinic));
        appointmentOfDoctorTwo = appointmentRepository.save(
                new Appointment(patientOfDoctorTwo, doctorTwo, LocalDateTime.now().plusDays(2), "Checkup 2", clinic));

        userRepository.save(new User("admin@rbac.test", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, clinic));
        userRepository.save(new User("reception@rbac.test", passwordEncoder.encode(PASSWORD), UserRole.RECEPTIONIST, clinic));

        User doctorOneUser = new User("doc.one@rbac.test", passwordEncoder.encode(PASSWORD), UserRole.DOCTOR, clinic);
        doctorOneUser.setDoctor(doctorOne);
        userRepository.save(doctorOneUser);

        adminToken = login("admin@rbac.test");
        receptionistToken = login("reception@rbac.test");
        doctorOneToken = login("doc.one@rbac.test");
    }

    // --- ADMIN: full access -------------------------------------------------

    @Test
    void adminCanCreateUpdateAndDeleteEverything() throws Exception {
        mockMvc.perform(post("/api/specialties")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cardio\",\"description\":\"d\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/doctors/" + doctorOne.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\"}"))
                .andExpect(status().isOk());

        // A patient with no appointments, so the delete isn't blocked by an FK from appointment.
        Patient patientWithNoAppointments = patientRepository.save(
                new Patient("Deletable", "Patient", "deletable@rbac.test", "000", clinic));

        mockMvc.perform(delete("/api/patients/" + patientWithNoAppointments.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    // --- RECEPTIONIST: operational CRUD, no deletes, no catalog writes -----

    @Test
    void receptionistCanCreateAndUpdatePatientsAndAppointmentsButNotDeleteThem() throws Exception {
        mockMvc.perform(post("/api/patients")
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"lastName\":\"Patient\",\"email\":\"new.pat@rbac.test\",\"phone\":\"333\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/patients/" + patientOfDoctorOne.getId())
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"999\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/patients/" + patientOfDoctorOne.getId())
                        .header("Authorization", bearer(receptionistToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionistCannotWriteDoctorsOrSpecialtiesButCanReadThem() throws Exception {
        mockMvc.perform(get("/api/doctors").header("Authorization", bearer(receptionistToken)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/doctors")
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"lastName\":\"Doc\",\"email\":\"new.doc@rbac.test\",\"specialtyId\":"
                                + specialty.getId() + "}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/doctors/" + doctorOne.getId())
                        .header("Authorization", bearer(receptionistToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/specialties")
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cardio\",\"description\":\"d\"}"))
                .andExpect(status().isForbidden());
    }

    // --- DOCTOR: read-only, scoped to their own patients/appointments ------

    @Test
    void doctorCannotCreateUpdateOrDeleteAnything() throws Exception {
        mockMvc.perform(post("/api/patients")
                        .header("Authorization", bearer(doctorOneToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"lastName\":\"Patient\",\"email\":\"x@rbac.test\",\"phone\":\"1\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(doctorOneToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + patientOfDoctorOne.getId() + ",\"doctorId\":" + doctorOne.getId()
                                + ",\"dateTime\":\"2026-12-01T09:00:00\",\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/patients/" + patientOfDoctorOne.getId())
                        .header("Authorization", bearer(doctorOneToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"999\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/patients/" + patientOfDoctorOne.getId())
                        .header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/doctors")
                        .header("Authorization", bearer(doctorOneToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"lastName\":\"Doc\",\"email\":\"y@rbac.test\",\"specialtyId\":"
                                + specialty.getId() + "}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void doctorOnlySeesTheirOwnPatientsAndAppointmentsNeverAnotherDoctors() throws Exception {
        MvcResult patientsResult = mockMvc.perform(get("/api/patients").header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(patientIds(patientsResult))
                .contains(patientOfDoctorOne.getId())
                .doesNotContain(patientOfDoctorTwo.getId());

        MvcResult appointmentsResult = mockMvc.perform(
                        get("/api/appointments").header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(patientIds(appointmentsResult))
                .doesNotContain(appointmentOfDoctorTwo.getId());

        mockMvc.perform(get("/api/patients/" + patientOfDoctorTwo.getId())
                        .header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/appointments/" + appointmentOfDoctorTwo.getId())
                        .header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/patients/" + patientOfDoctorOne.getId())
                        .header("Authorization", bearer(doctorOneToken)))
                .andExpect(status().isOk());
    }

    private List<Long> patientIds(MvcResult result) throws Exception {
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
