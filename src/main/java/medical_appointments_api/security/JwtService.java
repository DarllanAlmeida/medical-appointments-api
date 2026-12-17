package medical_appointments_api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import medical_appointments_api.entity.UserRole;
import medical_appointments_api.exception.InvalidTokenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

/**
 * Owns every JWT concern (signing, generation, parsing) behind one API. Access and refresh
 * tokens share the same signing key and claim shape; they are told apart only by the "type"
 * claim, so a refresh token can never be accepted where an access token is expected, or vice versa.
 */
@Component
public class JwtService {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TYPE = "type";
    private static final String CLAIM_CLINIC_ID = "clinicId";
    private static final String TOKEN_TYPE_ACCESS = "access";
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    private final SecretKey signingKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.access-token-expiration-ms}") long accessTokenExpirationMs,
            @Value("${security.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs) {

        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    public String generateAccessToken(String email, UserRole role, Long clinicId) {
        return buildToken(email, accessTokenExpirationMs, Map.of(
                CLAIM_TYPE, TOKEN_TYPE_ACCESS,
                CLAIM_ROLE, role.name(),
                CLAIM_CLINIC_ID, clinicId));
    }

    public String generateRefreshToken(String email, Long clinicId) {
        return buildToken(email, refreshTokenExpirationMs, Map.of(
                CLAIM_TYPE, TOKEN_TYPE_REFRESH,
                CLAIM_CLINIC_ID, clinicId));
    }

    public Long extractClinicId(Claims claims) {
        return claims.get(CLAIM_CLINIC_ID, Long.class);
    }

    /**
     * Lenient parse for the request filter: empty for any invalid, expired or malformed token, or
     * one that isn't an access token. The filter treats all of those the same way (request stays
     * unauthenticated), so there is no reason to distinguish them here.
     */
    public Optional<Claims> parseAccessToken(String token) {
        try {
            Claims claims = parseAllClaims(token);
            if (!TOKEN_TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class))) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Strict parse for POST /api/auth/refresh: a bad refresh token is a client-facing 401, not a
     * silent "just treat it as anonymous" like an access token would be.
     */
    public Claims parseRefreshToken(String token) {
        Claims claims;
        try {
            claims = parseAllClaims(token);
        } catch (JwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("Refresh token is invalid or expired.");
        }
        if (!TOKEN_TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class))) {
            throw new InvalidTokenException("Token is not a refresh token.");
        }
        return claims;
    }

    private String buildToken(String subject, long expirationMs, Map<String, Object> claims) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(subject)
                .claims(claims)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    private Claims parseAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
