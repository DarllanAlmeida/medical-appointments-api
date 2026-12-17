package medical_appointments_api.service;

import io.jsonwebtoken.Claims;
import medical_appointments_api.dto.AuthResponseDTO;
import medical_appointments_api.dto.LoginRequestDTO;
import medical_appointments_api.dto.RefreshRequestDTO;
import medical_appointments_api.entity.User;
import medical_appointments_api.exception.InvalidTokenException;
import medical_appointments_api.repository.UserRepository;
import medical_appointments_api.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Email is unique per clinic, not globally, so credentials alone can't identify a single user
     * the way they could before multi-tenancy — the request must say which clinic it's for. That
     * rules out Spring Security's AuthenticationManager/UserDetailsService here (their contract is
     * a single username string), so the credential check is done directly against the clinic-scoped
     * lookup instead.
     */
    public AuthResponseDTO login(LoginRequestDTO dto) {

        User user = userRepository.findByEmailAndClinicId(dto.getEmail(), dto.getClinicId())
                .filter(User::isActive)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        return issueTokens(user);
    }

    public AuthResponseDTO refresh(RefreshRequestDTO dto) {

        Claims claims = jwtService.parseRefreshToken(dto.getRefreshToken());
        Long clinicId = jwtService.extractClinicId(claims);

        User user = userRepository.findByEmailAndClinicId(claims.getSubject(), clinicId)
                .filter(User::isActive)
                .orElseThrow(() -> new InvalidTokenException("User is no longer active."));

        return issueTokens(user);
    }

    private AuthResponseDTO issueTokens(User user) {
        Long clinicId = user.getClinic().getId();
        String accessToken = jwtService.generateAccessToken(user.getEmail(), user.getRole(), clinicId);
        String refreshToken = jwtService.generateRefreshToken(user.getEmail(), clinicId);
        return new AuthResponseDTO(accessToken, refreshToken, user.getClinic().getName());
    }
}
