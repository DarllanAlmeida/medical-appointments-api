package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.CreateDemoRequestDTO;
import medical_appointments_api.dto.DemoRequestResponseDTO;
import medical_appointments_api.service.DemoRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demo-requests")
public class DemoRequestController {

    private final DemoRequestService demoRequestService;

    public DemoRequestController(DemoRequestService demoRequestService) {
        this.demoRequestService = demoRequestService;
    }

    // Public - reachable from the marketing landing page before a visitor has any account, so
    // unlike every other write endpoint in this codebase it takes no @PreAuthorize. See
    // SecurityConfig, which permitAll()s this exact method and path.
    @PostMapping
    public ResponseEntity<DemoRequestResponseDTO> createRequest(@RequestBody @Valid CreateDemoRequestDTO dto) {

        DemoRequestResponseDTO demoRequest = demoRequestService.createRequest(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(demoRequest);
    }

    // Unlike the POST above, reading the captured leads is sensitive (names, emails, phone
    // numbers of prospective customers) and not clinic-scoped, so it's restricted to ADMIN rather
    // than left public or opened to RECEPTIONIST too.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<DemoRequestResponseDTO> getRequests() {
        return demoRequestService.getRequests();
    }
}
