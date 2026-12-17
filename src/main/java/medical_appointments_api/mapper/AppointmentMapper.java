package medical_appointments_api.mapper;

import medical_appointments_api.dto.AppointmentResponseDTO;
import medical_appointments_api.dto.CreateAppointmentRequestDTO;
import medical_appointments_api.entity.Appointment;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

    public Appointment toEntity(CreateAppointmentRequestDTO dto, Patient patient, Doctor doctor, Clinic clinic){
        return new Appointment(
                patient,
                doctor,
                dto.getDateTime(),
                dto.getReason(),
                clinic
        );
    }

    public AppointmentResponseDTO toResponseDTO(Appointment appointment){
        return new AppointmentResponseDTO(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getDoctor().getId(),
                appointment.getDateTime(),
                appointment.getReason(),
                appointment.getStatus()
        );
    }
}
