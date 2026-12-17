package medical_appointments_api.mapper;

import medical_appointments_api.dto.CreatePatientRequestDTO;
import medical_appointments_api.dto.PatientResponseDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Patient;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {

    public Patient toEntity(CreatePatientRequestDTO dto, Clinic clinic){
        return new Patient(
                dto.getName(),
                dto.getLastName(),
                dto.getEmail(),
                dto.getPhone(),
                clinic
        );
    }

    public PatientResponseDTO toResponseDTO(Patient patient){
        return new PatientResponseDTO(
                patient.getId(),
                patient.getName(),
                patient.getLastName(),
                patient.getEmail(),
                patient.getPhone(),
                patient.isActive(),
                patient.getCreatedAt()
        );
    }
}
