package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.CreateSpecialtyRequestDTO;
import medical_appointments_api.dto.SpecialtyResponseDTO;
import medical_appointments_api.dto.UpdateSpecialtyRequestDTO;
import medical_appointments_api.service.SpecialtyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/specialties")
public class SpecialtyController {

    private final SpecialtyService specialtyService;

    public SpecialtyController(SpecialtyService specialtyService) {
        this.specialtyService = specialtyService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<SpecialtyResponseDTO> createSpecialty(@RequestBody @Valid CreateSpecialtyRequestDTO dto){

         SpecialtyResponseDTO specialty = specialtyService.createSpecialty(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(specialty);

    }

    @GetMapping
    public List<SpecialtyResponseDTO> getSpecialties(){
        return specialtyService.getSpecialties();
    }

    @GetMapping("/{id}")
    public SpecialtyResponseDTO getSpecialtyById(@PathVariable Long id){
        return specialtyService.getSpecialtyById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}")
    public SpecialtyResponseDTO updateSpecialty(@PathVariable Long id, @RequestBody UpdateSpecialtyRequestDTO dto) {

        return specialtyService.updateSpecialty(id, dto);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSpecialty(@PathVariable Long id) {

        specialtyService.deleteSpecialty(id);

        return ResponseEntity.noContent().build();
    }
}
