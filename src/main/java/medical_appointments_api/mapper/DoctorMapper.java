package medical_appointments_api.mapper;

import medical_appointments_api.dto.CreateDoctorRequestDTO;
import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Specialty;
import org.springframework.stereotype.Component;

@Component
public class DoctorMapper {

    public Doctor toEntity(CreateDoctorRequestDTO dto, Specialty specialty, Clinic clinic) {
        return new Doctor(
                dto.getName(),
                dto.getLastName(),
                dto.getEmail(),
                specialty,
                clinic
        );
    }

    public DoctorResponseDTO toResponseDTO(Doctor doctor) {
        return new DoctorResponseDTO(
                doctor.getId(),
                doctor.getName(),
                doctor.getLastName(),
                doctor.getEmail(),
                doctor.isActive(),
                doctor.getSpecialty().getId()
        );
    }
}
