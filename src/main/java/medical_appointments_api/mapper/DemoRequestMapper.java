package medical_appointments_api.mapper;

import medical_appointments_api.dto.CreateDemoRequestDTO;
import medical_appointments_api.dto.DemoRequestResponseDTO;
import medical_appointments_api.entity.DemoRequest;
import org.springframework.stereotype.Component;

@Component
public class DemoRequestMapper {

    public DemoRequest toEntity(CreateDemoRequestDTO dto) {
        return new DemoRequest(
                dto.getName(),
                dto.getClinicName(),
                dto.getEmail(),
                dto.getPhone(),
                dto.isConsentAccepted()
        );
    }

    public DemoRequestResponseDTO toResponseDTO(DemoRequest demoRequest) {
        return new DemoRequestResponseDTO(
                demoRequest.getId(),
                demoRequest.getName(),
                demoRequest.getClinicName(),
                demoRequest.getEmail(),
                demoRequest.getPhone(),
                demoRequest.isConsentAccepted(),
                demoRequest.getCreatedAt()
        );
    }
}
