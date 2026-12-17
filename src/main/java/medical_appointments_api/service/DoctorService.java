package medical_appointments_api.service;

import medical_appointments_api.dto.CreateDoctorRequestDTO;
import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.dto.UpdateDoctorRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Specialty;
import medical_appointments_api.exception.DoctorNotFoundException;
import medical_appointments_api.exception.SpecialtyNotFoundException;
import medical_appointments_api.mapper.DoctorMapper;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.DoctorRepository;
import medical_appointments_api.repository.SpecialtyRepository;
import medical_appointments_api.security.CurrentClinic;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final ClinicRepository clinicRepository;
    private final DoctorMapper doctorMapper;

    public DoctorService(
            DoctorRepository doctorRepository,
            SpecialtyRepository specialtyRepository,
            ClinicRepository clinicRepository,
            DoctorMapper doctorMapper) {

        this.doctorRepository = doctorRepository;
        this.specialtyRepository = specialtyRepository;
        this.clinicRepository = clinicRepository;
        this.doctorMapper = doctorMapper;
    }

    public DoctorResponseDTO createDoctor(CreateDoctorRequestDTO dto) {

        Long clinicId = CurrentClinic.resolveClinicId();

        Specialty specialty = specialtyRepository
                .findByIdAndClinicId(dto.getSpecialtyId(), clinicId)
                .orElseThrow(() ->
                        new SpecialtyNotFoundException(dto.getSpecialtyId())
                );

        Doctor doctor = doctorMapper.toEntity(dto, specialty, currentClinic(clinicId));

        Doctor savedDoctor = doctorRepository.save(doctor);

        return doctorMapper.toResponseDTO(savedDoctor);
    }

    public List<DoctorResponseDTO> getDoctors() {

        return doctorRepository.findAllByClinicIdAndActiveTrue(CurrentClinic.resolveClinicId())
                .stream()
                .map(doctorMapper::toResponseDTO)
                .toList();
    }

    public List<DoctorResponseDTO> getDoctorsBySpecialty(Long specialtyId) {

        return doctorRepository.findBySpecialtyIdAndClinicIdAndActiveTrue(specialtyId, CurrentClinic.resolveClinicId())
                .stream()
                .map(doctorMapper::toResponseDTO)
                .toList();
    }

    public DoctorResponseDTO getDoctorById(Long id) {

        Doctor doctor = doctorRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new DoctorNotFoundException(id)
                );

        return doctorMapper.toResponseDTO(doctor);
    }

    public DoctorResponseDTO updateDoctor(
            Long id,
            UpdateDoctorRequestDTO dto) {

        Long clinicId = CurrentClinic.resolveClinicId();

        Doctor doctor = doctorRepository
                .findByIdAndClinicId(id, clinicId)
                .orElseThrow(() ->
                        new DoctorNotFoundException(id)
                );

        if (dto.getName() != null) {
            doctor.setName(dto.getName());
        }

        if (dto.getLastName() != null) {
            doctor.setLastName(dto.getLastName());
        }

        if (dto.getEmail() != null) {
            doctor.setEmail(dto.getEmail());
        }

        if (dto.getActive() != null) {
            doctor.setActive(dto.getActive());
        }

        if (dto.getSpecialtyId() != null) {

            Specialty specialty = specialtyRepository
                    .findByIdAndClinicId(dto.getSpecialtyId(), clinicId)
                    .orElseThrow(() ->
                            new SpecialtyNotFoundException(dto.getSpecialtyId())
                    );

            doctor.setSpecialty(specialty);
        }

        Doctor updatedDoctor = doctorRepository.save(doctor);

        return doctorMapper.toResponseDTO(updatedDoctor);
    }

    // Soft-delete: a doctor may be referenced by historical appointments, so physically deleting
    // the row would break that history. Deactivating also removes them from normal listings
    // (findAllByClinicIdAndActiveTrue) while GET /{id} can still reach the record.
    public void deleteDoctor(Long id) {

        Doctor doctor = doctorRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new DoctorNotFoundException(id)
                );

        doctor.setActive(false);
        doctorRepository.save(doctor);
    }

    private Clinic currentClinic(Long clinicId) {
        return clinicRepository.findById(clinicId)
                .orElseThrow(() -> new IllegalStateException("Authenticated clinic not found: " + clinicId));
    }
}
