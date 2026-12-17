package medical_appointments_api.mapper;

import medical_appointments_api.dto.CreateWaitlistEntryRequestDTO;
import medical_appointments_api.dto.WaitlistEntryResponseDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.WaitlistEntry;
import org.springframework.stereotype.Component;

@Component
public class WaitlistEntryMapper {

    public WaitlistEntry toEntity(CreateWaitlistEntryRequestDTO dto, Patient patient, Doctor doctor, Clinic clinic) {
        return new WaitlistEntry(
                patient,
                doctor,
                dto.getReason(),
                dto.getPreferredDate(),
                clinic
        );
    }

    public WaitlistEntryResponseDTO toResponseDTO(WaitlistEntry entry) {
        return new WaitlistEntryResponseDTO(
                entry.getId(),
                entry.getPatient().getId(),
                entry.getDoctor().getId(),
                entry.getReason(),
                entry.getPreferredDate(),
                entry.getCreatedAt()
        );
    }
}
