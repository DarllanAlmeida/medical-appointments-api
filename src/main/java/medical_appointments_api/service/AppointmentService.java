package medical_appointments_api.service;

import medical_appointments_api.dto.AppointmentResponseDTO;
import medical_appointments_api.dto.CreateAppointmentRequestDTO;
import medical_appointments_api.dto.UpdateAppointmentRequestDTO;
import medical_appointments_api.entity.Appointment;
import medical_appointments_api.entity.AppointmentStatus;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.exception.AppointmentNotFoundException;
import medical_appointments_api.exception.AppointmentOverlapException;
import medical_appointments_api.exception.DoctorNotFoundException;
import medical_appointments_api.exception.InactiveAppointmentResourceException;
import medical_appointments_api.exception.PatientNotFoundException;
import medical_appointments_api.mapper.AppointmentMapper;
import medical_appointments_api.repository.AppointmentRepository;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.DoctorRepository;
import medical_appointments_api.repository.PatientRepository;
import medical_appointments_api.security.AuthenticatedUser;
import medical_appointments_api.security.CurrentClinic;
import medical_appointments_api.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentMapper appointmentMapper;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ClinicRepository clinicRepository;
    private final long appointmentDurationMinutes;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            AppointmentMapper appointmentMapper,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            ClinicRepository clinicRepository,
            @Value("${appointment.duration-minutes:30}") long appointmentDurationMinutes) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentMapper = appointmentMapper;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.clinicRepository = clinicRepository;
        this.appointmentDurationMinutes = appointmentDurationMinutes;
    }

    public AppointmentResponseDTO createAppointment(CreateAppointmentRequestDTO dto){

        Long clinicId = CurrentClinic.resolveClinicId();

        Patient patient = patientRepository
                .findByIdAndClinicId(dto.getPatientId(), clinicId)
                .orElseThrow(() ->
                        new PatientNotFoundException(dto.getPatientId())
                );

        Doctor doctor = doctorRepository
                .findByIdAndClinicId(dto.getDoctorId(), clinicId)
                .orElseThrow(() ->
                        new DoctorNotFoundException(dto.getDoctorId())
                );

        // Only new appointments are blocked this way - an existing appointment must stay
        // editable/cancellable even after its doctor or patient is later deactivated, so this
        // check is never applied in updateAppointment.
        if (!patient.isActive()) {
            throw new InactiveAppointmentResourceException("Patient", patient.getId());
        }

        if (!doctor.isActive()) {
            throw new InactiveAppointmentResourceException("Doctor", doctor.getId());
        }

        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new IllegalStateException("Authenticated clinic not found: " + clinicId));

        assertNoOverlap(doctor.getId(), clinicId, dto.getDateTime(), null);

        Appointment appointment = appointmentMapper.toEntity(
                dto,
                patient,
                doctor,
                clinic
        );

        Appointment savedAppointment = appointmentRepository.save(appointment);

        return appointmentMapper.toResponseDTO(savedAppointment);

    }

    public AppointmentResponseDTO updateAppointment(Long id, UpdateAppointmentRequestDTO dto) {

        Long clinicId = CurrentClinic.resolveClinicId();

        Appointment appointment = appointmentRepository
                .findByIdAndClinicId(id, clinicId)
                .orElseThrow(() ->
                        new AppointmentNotFoundException(id)
                );

        if (dto.getDateTime() != null) {
            assertNoOverlap(appointment.getDoctor().getId(), clinicId, dto.getDateTime(), id);
            appointment.setDateTime(dto.getDateTime());
        }

        if (dto.getReason() != null) {
            appointment.setReason(dto.getReason());
        }

        if (dto.getStatus() != null) {
            appointment.setStatus(dto.getStatus());
        }

        Appointment updatedAppointment = appointmentRepository.save(appointment);

        return appointmentMapper.toResponseDTO(updatedAppointment);
    }

    // Soft-delete: "deleting" an appointment cancels it (status = CANCELLED) rather than removing
    // the row, so it stays part of the patient's/doctor's history. A cancelled appointment also
    // frees up its slot - assertNoOverlap ignores CANCELLED appointments when checking conflicts.
    public void deleteAppointment(Long id) {

        Appointment appointment = appointmentRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new AppointmentNotFoundException(id)
                );

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(appointment);
    }

    private void assertNoOverlap(Long doctorId, Long clinicId, LocalDateTime dateTime, Long excludeAppointmentId) {

        LocalDateTime windowStart = dateTime.minusMinutes(appointmentDurationMinutes);
        LocalDateTime windowEnd = dateTime.plusMinutes(appointmentDurationMinutes);

        boolean overlaps = appointmentRepository.existsOverlapping(
                doctorId, clinicId, excludeAppointmentId, windowStart, windowEnd);

        if (overlaps) {
            throw new AppointmentOverlapException(doctorId, dateTime);
        }
    }

    public List<AppointmentResponseDTO> getAppointments() {

        Long clinicId = CurrentClinic.resolveClinicId();
        AuthenticatedUser currentUser = CurrentUser.resolve();

        List<Appointment> appointments = isDoctorScoped(currentUser)
                ? appointmentRepository.findAllByClinicIdAndDoctorId(clinicId, currentUser.getDoctorId())
                : appointmentRepository.findAllByClinicId(clinicId);

        return appointments.stream()
                .map(appointmentMapper::toResponseDTO)
                .toList();

    }

    public AppointmentResponseDTO getAppointmentById(Long id){

        Long clinicId = CurrentClinic.resolveClinicId();
        AuthenticatedUser currentUser = CurrentUser.resolve();

        Appointment appointment = (isDoctorScoped(currentUser)
                ? appointmentRepository.findByIdAndClinicIdAndDoctorId(id, clinicId, currentUser.getDoctorId())
                : appointmentRepository.findByIdAndClinicId(id, clinicId))
                .orElseThrow(() ->
                        new AppointmentNotFoundException(id)

                );
        return appointmentMapper.toResponseDTO(appointment);


    }

    // A DOCTOR with no linked Doctor record is scoped to see nothing, rather than falling back to
    // the whole clinic's data.
    private boolean isDoctorScoped(AuthenticatedUser currentUser) {
        return currentUser.getRole() == UserRole.DOCTOR;
    }

}
