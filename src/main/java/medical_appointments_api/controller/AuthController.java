package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.AuthResponseDTO;
import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.dto.RefreshRequestDTO;
import medical_appointments_api.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponseDTO login(@RequestBody @Valid LoginRequestDTO dto) {
        return authService.login(dto);
    }

    @PostMapping("/refresh")
    public AuthResponseDTO refresh(@RequestBody @Valid RefreshRequestDTO dto) {
        return authService.refresh(dto);
    }
}
