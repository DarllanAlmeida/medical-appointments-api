package medical_appointments_api.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import medical_appointments_api.entity.User;
import medical_appointments_api.repository.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Authenticates each request from its "Authorization: Bearer <access token>" header. Deliberately
 * never rejects a request itself: an absent, malformed, expired or otherwise invalid token just
 * leaves the SecurityContext empty, and the authorization rules configured in SecurityConfig (plus
 * JwtAuthenticationEntryPoint) are the single place that turns "not authenticated" into a 401.
 * <p>
 * Re-fetches the User on every request (by email + clinicId, both taken from the token's own
 * claims, never from the client) so a deactivated user's tokens stop working promptly instead of
 * only at next login.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            String token = authorizationHeader.substring(BEARER_PREFIX.length());
            Optional<Claims> claims = jwtService.parseAccessToken(token);

            if (claims.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
                authenticate(request, claims.get());
            }
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, Claims claims) {
        String email = claims.getSubject();
        Long clinicId = jwtService.extractClinicId(claims);

        if (clinicId == null) {
            return;
        }

        userRepository.findByEmailAndClinicId(email, clinicId)
                .filter(User::isActive)
                .ifPresent(user -> {
                    Long doctorId = user.getDoctor() != null ? user.getDoctor().getId() : null;
                    AuthenticatedUser principal = new AuthenticatedUser(clinicId, user.getEmail(), user.getRole(), doctorId);

                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authToken);
                });
    }
}
