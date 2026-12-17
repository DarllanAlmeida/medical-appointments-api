package medical_appointments_api;

import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.entity.Appointment;
import medical_appointments_api.entity.AppointmentStatus;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the appointment gaps closed in this change:
 * - PATCH/DELETE now exist, respect the same RBAC as the rest of the API (ADMIN/RECEPTIONIST
 *   only), and DELETE cancels (status = CANCELLED) rather than physically removing the row.
 * - Overlap validation: a doctor can't have two non-cancelled appointments whose windows
 *   (appointment.duration-minutes = 30 in the test profile default) intersect, on create or on
 *   reschedule via PATCH, but a cancelled appointment no longer blocks that slot.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AppointmentSchedulingTest {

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
    private Doctor doctorA;
    private Doctor doctorB;
    private Patient patientOne;
    private Patient patientTwo;

    private String adminToken;
    private String receptionistToken;
    private String doctorToken;

    @BeforeEach
    void setUp() throws Exception {
        appointmentRepository.deleteAll();
        userRepository.deleteAll();
        doctorRepository.deleteAll();
        patientRepository.deleteAll();
        specialtyRepository.deleteAll();
        clinicRepository.deleteAll();

        clinic = clinicRepository.save(new Clinic("Scheduling Test Clinic"));
        Specialty specialty = specialtyRepository.save(new Specialty("General", "General practice", clinic));

        doctorA = doctorRepository.save(new Doctor("Doc", "A", "doc.a@sched.test", specialty, clinic));
        doctorB = doctorRepository.save(new Doctor("Doc", "B", "doc.b@sched.test", specialty, clinic));

        patientOne = patientRepository.save(new Patient("Pat", "One", "pat.one@sched.test", "111", clinic));
        patientTwo = patientRepository.save(new Patient("Pat", "Two", "pat.two@sched.test", "222", clinic));

        userRepository.save(new User("admin@sched.test", passwordEncoder.encode(PASSWORD), UserRole.ADMIN, clinic));
        userRepository.save(new User("reception@sched.test", passwordEncoder.encode(PASSWORD), UserRole.RECEPTIONIST, clinic));

        User doctorUser = new User("doc.a@sched.test", passwordEncoder.encode(PASSWORD), UserRole.DOCTOR, clinic);
        doctorUser.setDoctor(doctorA);
        userRepository.save(doctorUser);

        adminToken = login("admin@sched.test");
        receptionistToken = login("reception@sched.test");
        doctorToken = login("doc.a@sched.test");
    }

    // --- RBAC on the new endpoints -------------------------------------------------------------

    @Test
    void doctorCannotUpdateOrDeleteAppointments() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));

        mockMvc.perform(patch("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(doctorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Rescheduled\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(doctorToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionistCanUpdateAndCancelAppointments() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));

        mockMvc.perform(patch("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(receptionistToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Follow-up\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(receptionistToken)))
                .andExpect(status().isNoContent());
    }

    // --- PATCH: reschedule / change reason / change status --------------------------------------

    @Test
    void adminCanRescheduleChangeReasonAndMarkAnAppointmentCompleted() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));

        MvcResult result = mockMvc.perform(patch("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateTime\":\"2026-12-01T11:00:00\",\"reason\":\"Rescheduled checkup\","
                                + "\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("reason").asString()).isEqualTo("Rescheduled checkup");
        assertThat(body.get("status").asString()).isEqualTo("COMPLETED");
        assertThat(body.get("dateTime").asString()).startsWith("2026-12-01T11:00");
    }

    // --- DELETE: soft-cancel, not a physical delete --------------------------------------------

    @Test
    void deletingAnAppointmentCancelsItInsteadOfRemovingTheRow() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));

        mockMvc.perform(delete("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        assertThat(appointmentRepository.findById(appointment.getId())).isPresent();

        MvcResult result = mockMvc.perform(get("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("status").asString()).isEqualTo("CANCELLED");
    }

    // --- Overlap validation ----------------------------------------------------------------------

    @Test
    void creatingAnAppointmentOverlappingAnExistingOneForTheSameDoctorReturns409() throws Exception {
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated());

        // 15 minutes later, well inside the 30-minute slot already booked for doctorA.
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientTwo.getId(), doctorA.getId(), "2026-12-01T09:15:00")))
                .andExpect(status().isConflict());
    }

    @Test
    void aDifferentDoctorAtTheExactSameTimeDoesNotConflict() throws Exception {
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientTwo.getId(), doctorB.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated());
    }

    @Test
    void backToBackAppointmentsExactlyOneSlotApartDoNotConflict() throws Exception {
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated());

        // Exactly 30 minutes later (the configured duration) - adjacent, not overlapping.
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientTwo.getId(), doctorA.getId(), "2026-12-01T09:30:00")))
                .andExpect(status().isCreated());
    }

    @Test
    void reschedulingIntoAnotherAppointmentsSlotForTheSameDoctorReturns409() throws Exception {
        MvcResult firstResult = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated())
                .andReturn();
        Long firstId = objectMapper.readTree(firstResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientTwo.getId(), doctorA.getId(), "2026-12-01T11:00:00")))
                .andExpect(status().isCreated());

        // Move the first appointment on top of the second one - same doctor, same time.
        mockMvc.perform(patch("/api/appointments/" + firstId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateTime\":\"2026-12-01T11:00:00\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void aCancelledAppointmentNoLongerBlocksItsOldSlot() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(appointment);

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientTwo.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isCreated());
    }

    // --- Inactive doctor/patient block only NEW appointments, never edits to existing ones -----

    @Test
    void creatingAnAppointmentForAnInactiveDoctorReturns409() throws Exception {
        doctorA.setActive(false);
        doctorRepository.save(doctorA);

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isConflict());
    }

    @Test
    void creatingAnAppointmentForAnInactivePatientReturns409() throws Exception {
        patientOne.setActive(false);
        patientRepository.save(patientOne);

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(patientOne.getId(), doctorA.getId(), "2026-12-01T09:00:00")))
                .andExpect(status().isConflict());
    }

    @Test
    void anExistingAppointmentCanStillBeEditedAndCancelledAfterItsDoctorIsDeactivated() throws Exception {
        Appointment appointment = appointmentRepository.save(new Appointment(
                patientOne, doctorA, LocalDateTime.of(2026, 12, 1, 9, 0), "Checkup", clinic));

        doctorA.setActive(false);
        doctorRepository.save(doctorA);

        mockMvc.perform(patch("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Still editable\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/appointments/" + appointment.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    private String createJson(Long patientId, Long doctorId, String isoDateTime) {
        return "{\"patientId\":" + patientId + ",\"doctorId\":" + doctorId
                + ",\"dateTime\":\"" + isoDateTime + "\",\"reason\":\"Checkup\"}";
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
