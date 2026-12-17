package medical_appointments_api.service;

import medical_appointments_api.dto.CreatePatientRequestDTO;
import medical_appointments_api.dto.PatientResponseDTO;
import medical_appointments_api.dto.UpdatePatientRequestDTO;
import medical_appointments_api.entity.Clinic;
import medical_appointments_api.entity.Patient;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.exception.PatientNotFoundException;
import medical_appointments_api.mapper.PatientMapper;
import medical_appointments_api.repository.ClinicRepository;
import medical_appointments_api.repository.PatientRepository;
import medical_appointments_api.security.AuthenticatedUser;
import medical_appointments_api.security.CurrentClinic;
import medical_appointments_api.security.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final PatientMapper patientMapper;

    public PatientService(PatientRepository patientRepository, ClinicRepository clinicRepository, PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.patientMapper = patientMapper;
    }

    public PatientResponseDTO createPatient(CreatePatientRequestDTO dto){

        Patient patient = patientMapper.toEntity(dto, currentClinic());

        Patient savedPatient = patientRepository.save(patient);

        return patientMapper.toResponseDTO(savedPatient);
    }

    public List<PatientResponseDTO> getPatients(){

        Long clinicId = CurrentClinic.resolveClinicId();
        AuthenticatedUser currentUser = CurrentUser.resolve();

        List<Patient> patients = isDoctorScoped(currentUser)
                ? patientRepository.findAllByClinicIdAndDoctorId(clinicId, currentUser.getDoctorId())
                : patientRepository.findAllByClinicIdAndActiveTrue(clinicId);

        return patients.stream()
                .map(patientMapper::toResponseDTO)
                .toList();
    }

    public PatientResponseDTO getPatientById(Long id){

        Long clinicId = CurrentClinic.resolveClinicId();
        AuthenticatedUser currentUser = CurrentUser.resolve();

        Patient patient = (isDoctorScoped(currentUser)
                ? patientRepository.findByIdAndClinicIdAndDoctorId(id, clinicId, currentUser.getDoctorId())
                : patientRepository.findByIdAndClinicId(id, clinicId))
                .orElseThrow(() ->
                        new PatientNotFoundException(id)
                );
        return patientMapper.toResponseDTO(patient);
    }

    // A DOCTOR with no linked Doctor record is scoped to see nothing, rather than falling back to
    // the whole clinic's data.
    private boolean isDoctorScoped(AuthenticatedUser currentUser) {
        return currentUser.getRole() == UserRole.DOCTOR;
    }

    public PatientResponseDTO updatePatient(Long id, UpdatePatientRequestDTO dto){

        Patient patient = patientRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new PatientNotFoundException(id)
                );

        if (dto.getName() != null) {
            patient.setName(dto.getName());
        }

        if (dto.getLastName() != null) {
            patient.setLastName(dto.getLastName());
        }

        if (dto.getEmail() != null) {
            patient.setEmail(dto.getEmail());
        }

        if (dto.getPhone() != null) {
            patient.setPhone(dto.getPhone());
        }

        if (dto.getActive() != null) {
            patient.setActive(dto.getActive());
        }

        Patient updatedPatient = patientRepository.save(patient);

        return patientMapper.toResponseDTO(updatedPatient);

    }

    // Soft-delete: a patient may be referenced by historical appointments, so physically
    // deleting the row would break that history. Deactivating also removes them from normal
    // listings (findAllByClinicIdAndActiveTrue) while GET /{id} can still reach the record.
    public void deletePatient(Long id){

        Patient patient = patientRepository
                .findByIdAndClinicId(id, CurrentClinic.resolveClinicId())
                .orElseThrow(() ->
                        new PatientNotFoundException(id)
                );
        patient.setActive(false);
        patientRepository.save(patient);
    }

    private Clinic currentClinic() {
        Long clinicId = CurrentClinic.resolveClinicId();
        return clinicRepository.findById(clinicId)
                .orElseThrow(() -> new IllegalStateException("Authenticated clinic not found: " + clinicId));
    }

}
