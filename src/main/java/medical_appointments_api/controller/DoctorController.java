package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.CreateDoctorRequestDTO;
import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.dto.UpdateDoctorRequestDTO;
import medical_appointments_api.service.DoctorService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<DoctorResponseDTO> createDoctor(
            @RequestBody @Valid CreateDoctorRequestDTO dto) {

        DoctorResponseDTO doctor = doctorService.createDoctor(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(doctor);
    }

    @GetMapping
    public List<DoctorResponseDTO> getDoctors() {
        return doctorService.getDoctors();
    }

    @GetMapping("/{id}")
    public DoctorResponseDTO getDoctorById(@PathVariable Long id) {
        return doctorService.getDoctorById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}")
    public DoctorResponseDTO updateDoctor(
            @PathVariable Long id,
            @RequestBody UpdateDoctorRequestDTO dto) {

        return doctorService.updateDoctor(id, dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDoctor(@PathVariable Long id) {

        doctorService.deleteDoctor(id);

        return ResponseEntity.noContent().build();
    }
}
