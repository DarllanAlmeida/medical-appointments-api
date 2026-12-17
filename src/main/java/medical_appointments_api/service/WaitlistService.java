package medical_appointments_api.service;

import medical_appointments_api.dto.CreateWaitlistEntryRequestDTO;
import medical_appointments_api.dto.WaitlistEntryResponseDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Doctor;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.WaitlistEntry;
import medical_appointments_api.exception.DoctorNotFoundException;
import medical_appointments_api.exception.PatientNotFoundException;
import medical_appointments_api.mapper.WaitlistEntryMapper;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.DoctorRepository;
import medical_appointments_api.repository.PatientRepository;
import medical_appointments_api.repository.WaitlistEntryRepository;
import medical_appointments_api.security.CurrentClinic;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WaitlistService {

    private final WaitlistEntryRepository waitlistEntryRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ClinicRepository clinicRepository;
    private final WaitlistEntryMapper waitlistEntryMapper;

    public WaitlistService(
            WaitlistEntryRepository waitlistEntryRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            ClinicRepository clinicRepository,
            WaitlistEntryMapper waitlistEntryMapper) {
        this.waitlistEntryRepository = waitlistEntryRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.clinicRepository = clinicRepository;
        this.waitlistEntryMapper = waitlistEntryMapper;
    }

    public WaitlistEntryResponseDTO createEntry(CreateWaitlistEntryRequestDTO dto) {

        Long clinicId = CurrentClinic.resolveClinicId();

        Patient patient = patientRepository
                .findByIdAndClinicId(dto.getPatientId(), clinicId)
                .orElseThrow(() -> new PatientNotFoundException(dto.getPatientId()));

        Doctor doctor = doctorRepository
                .findByIdAndClinicId(dto.getDoctorId(), clinicId)
                .orElseThrow(() -> new DoctorNotFoundException(dto.getDoctorId()));

        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new IllegalStateException("Authenticated clinic not found: " + clinicId));

        WaitlistEntry entry = waitlistEntryMapper.toEntity(dto, patient, doctor, clinic);
        WaitlistEntry savedEntry = waitlistEntryRepository.save(entry);

        return waitlistEntryMapper.toResponseDTO(savedEntry);
    }

    public List<WaitlistEntryResponseDTO> getEntries() {
        return waitlistEntryRepository.findAllByClinicIdOrderByCreatedAtDesc(CurrentClinic.resolveClinicId())
                .stream()
                .map(waitlistEntryMapper::toResponseDTO)
                .toList();
    }
}
