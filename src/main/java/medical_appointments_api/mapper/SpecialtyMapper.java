package medical_appointments_api.mapper;

import medical_appointments_api.dto.CreateSpecialtyRequestDTO;
import medical_appointments_api.dto.SpecialtyResponseDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Specialty;
import org.springframework.stereotype.Component;

@Component
public class SpecialtyMapper {

    public Specialty toEntity(CreateSpecialtyRequestDTO dto, Clinic clinic) {
        return new Specialty(dto.getName(), dto.getDescription(), clinic);
    }

    public SpecialtyResponseDTO toResponseDTO(Specialty specialty) {
        return new SpecialtyResponseDTO(
                specialty.getId(),
                specialty.getName(),
                specialty.getDescription(),
                specialty.isActive()
        );
    }
}
