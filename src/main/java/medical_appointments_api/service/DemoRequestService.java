package medical_appointments_api.service;

import medical_appointments_api.dto.CreateDemoRequestDTO;
import medical_appointments_api.dto.DemoRequestResponseDTO;
import medical_appointments_api.entity.DemoRequest;
import medical_appointments_api.mapper.DemoRequestMapper;
import medical_appointments_api.repository.DemoRequestRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DemoRequestService {

    private final DemoRequestRepository demoRequestRepository;
    private final DemoRequestMapper demoRequestMapper;

    public DemoRequestService(DemoRequestRepository demoRequestRepository, DemoRequestMapper demoRequestMapper) {
        this.demoRequestRepository = demoRequestRepository;
        this.demoRequestMapper = demoRequestMapper;
    }

    public DemoRequestResponseDTO createRequest(CreateDemoRequestDTO dto) {
        DemoRequest demoRequest = demoRequestMapper.toEntity(dto);
        DemoRequest savedDemoRequest = demoRequestRepository.save(demoRequest);
        return demoRequestMapper.toResponseDTO(savedDemoRequest);
    }

    public List<DemoRequestResponseDTO> getRequests() {
        return demoRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(demoRequestMapper::toResponseDTO)
                .toList();
    }
}
