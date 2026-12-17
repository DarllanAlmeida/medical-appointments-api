package medical_appointments_api.service;

import medical_appointments_api.dto.CreateSpecialtyRequestDTO;
import medical_appointments_api.dto.SpecialtyResponseDTO;
import medical_appointments_api.dto.UpdateSpecialtyRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Specialty;
import medical_appointments_api.exception.SpecialtyNotFoundException;
import medical_appointments_api.mapper.SpecialtyMapper;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.SpecialtyRepository;
import medical_appointments_api.security.CurrentClinic;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SpecialtyService {

    private final SpecialtyRepository specialtyRepository;
    private final ClinicRepository clinicRepository;
    private final SpecialtyMapper specialtyMapper;

    public SpecialtyService(
            SpecialtyRepository specialtyRepository,
            ClinicRepository clinicRepository,
            SpecialtyMapper specialtyMapper) {
        this.specialtyRepository = specialtyRepository;
        this.clinicRepository = clinicRepository;
        this.specialtyMapper = specialtyMapper;
    }


    public SpecialtyResponseDTO createSpecialty(CreateSpecialtyRequestDTO dto) {

        Specialty specialty = specialtyRepository.save(
                specialtyMapper.toEntity(dto, currentClinic())
        );

        return specialtyMapper.toResponseDTO(specialty);
    }


    public List<SpecialtyResponseDTO> getSpecialties(){
        return specialtyRepository.findAllByClinicIdAndActiveTrue(CurrentClinic.resolveClinicId())
                .stream()
                .map(specialtyMapper::toResponseDTO)
                .toList();

    }

    public SpecialtyResponseDTO getSpecialtyById(Long id) {

        Specialty specialty = specialtyRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new SpecialtyNotFoundException(id)
                );

        return specialtyMapper.toResponseDTO(specialty);
    }

    public SpecialtyResponseDTO updateSpecialty(Long id, UpdateSpecialtyRequestDTO dto) {

        Specialty specialty = specialtyRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new SpecialtyNotFoundException(id)
                );

        if (dto.getName() != null) {
            specialty.setName(dto.getName());
        }

        if (dto.getDescription() != null) {
            specialty.setDescription(dto.getDescription());
        }

        if (dto.getActive() != null) {
            specialty.setActive(dto.getActive());
        }

        Specialty updatedSpecialty = specialtyRepository.save(specialty);

        return specialtyMapper.toResponseDTO(updatedSpecialty);
    }

    // Soft-delete: a specialty may be referenced by doctors (some possibly historical/inactive
    // themselves), so physically deleting the row could break that reference. Deactivating also
    // removes it from normal listings (findAllByClinicIdAndActiveTrue) while GET /{id} still works.
    public void deleteSpecialty(Long id) {

        Specialty specialty = specialtyRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new SpecialtyNotFoundException(id)
                );

        specialty.setActive(false);
        specialtyRepository.save(specialty);
    }

    private Clinic currentClinic() {
        Long clinicId = CurrentClinic.resolveClinicId();
        return clinicRepository.findById(clinicId)
                .orElseThrow(() -> new IllegalStateException("Authenticated clinic not found: " + clinicId));
    }

}
