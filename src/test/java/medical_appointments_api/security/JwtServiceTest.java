package medical_appointments_api.security;

import io.jsonwebtoken.Claims;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.exception.InvalidTokenException;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-with-enough-length-for-hs256";
    private static final Long CLINIC_ID = 42L;

    private final JwtService jwtService = new JwtService(SECRET, 60_000L, 604_800_000L);

    @Test
    void accessTokenRoundTripsToTheSameSubjectRoleAndClinic() {
        String token = jwtService.generateAccessToken("doctor@example.com", UserRole.DOCTOR, CLINIC_ID);

        Optional<Claims> claims = jwtService.parseAccessToken(token);

        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("doctor@example.com");
        assertThat(claims.get().get("role", String.class)).isEqualTo("DOCTOR");
        assertThat(jwtService.extractClinicId(claims.get())).isEqualTo(CLINIC_ID);
    }

    @Test
    void parseAccessTokenIsEmptyForATamperedToken() {
        String token = jwtService.generateAccessToken("admin@example.com", UserRole.ADMIN, CLINIC_ID);

        Optional<Claims> claims = jwtService.parseAccessToken(token + "tampered");

        assertThat(claims).isEmpty();
    }

    @Test
    void parseAccessTokenIsEmptyForAnExpiredToken() {
        JwtService alreadyExpired = new JwtService(SECRET, -1L, 604_800_000L);
        String token = alreadyExpired.generateAccessToken("admin@example.com", UserRole.ADMIN, CLINIC_ID);

        Optional<Claims> claims = alreadyExpired.parseAccessToken(token);

        assertThat(claims).isEmpty();
    }

    @Test
    void parseAccessTokenIsEmptyForARefreshToken() {
        String refreshToken = jwtService.generateRefreshToken("receptionist@example.com", CLINIC_ID);

        Optional<Claims> claims = jwtService.parseAccessToken(refreshToken);

        assertThat(claims).isEmpty();
    }

    @Test
    void refreshTokenRoundTripsToTheSameSubjectAndClinic() {
        String token = jwtService.generateRefreshToken("doctor@example.com", CLINIC_ID);

        Claims claims = jwtService.parseRefreshToken(token);

        assertThat(claims.getSubject()).isEqualTo("doctor@example.com");
        assertThat(jwtService.extractClinicId(claims)).isEqualTo(CLINIC_ID);
    }

    @Test
    void parseRefreshTokenRejectsAnAccessToken() {
        String accessToken = jwtService.generateAccessToken("doctor@example.com", UserRole.DOCTOR, CLINIC_ID);

        assertThatThrownBy(() -> jwtService.parseRefreshToken(accessToken))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void parseRefreshTokenRejectsAMalformedToken() {
        assertThatThrownBy(() -> jwtService.parseRefreshToken("not-a-jwt"))
                .isInstanceOf(InvalidTokenException.class);
    }
}
