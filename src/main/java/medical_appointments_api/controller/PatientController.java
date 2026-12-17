package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.CreatePatientRequestDTO;
import medical_appointments_api.dto.PatientResponseDTO;
import medical_appointments_api.dto.UpdatePatientRequestDTO;
import medical_appointments_api.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping
    public ResponseEntity<PatientResponseDTO> createPatient(
            @RequestBody @Valid CreatePatientRequestDTO dto){

        PatientResponseDTO patient = patientService.createPatient(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(patient);
    }

    @GetMapping
    public List<PatientResponseDTO> getPatients(){
        return patientService.getPatients();
    }


    @GetMapping("/{id}")
    public PatientResponseDTO getPatientById(@PathVariable Long id) {
        return patientService.getPatientById(id);
    }


    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PatchMapping("/{id}")
    public PatientResponseDTO updatePatient(
            @PathVariable Long id, @RequestBody UpdatePatientRequestDTO dto){

        return patientService.updatePatient(id, dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePatient(@PathVariable Long id) {

        patientService.deletePatient(id);

        return ResponseEntity.noContent().build();
    }
}
