package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.CreateWaitlistEntryRequestDTO;
import medical_appointments_api.dto.WaitlistEntryResponseDTO;
import medical_appointments_api.service.WaitlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping
    public ResponseEntity<WaitlistEntryResponseDTO> createEntry(
            @RequestBody @Valid CreateWaitlistEntryRequestDTO dto) {

        WaitlistEntryResponseDTO entry = waitlistService.createEntry(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(entry);
    }

    @GetMapping
    public List<WaitlistEntryResponseDTO> getEntries() {
        return waitlistService.getEntries();
    }
}
