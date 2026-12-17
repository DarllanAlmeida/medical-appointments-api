package medical_appointments_api.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * The single place every service resolves "who is making this request" from, for role-based
 * scoping decisions (e.g. a DOCTOR only seeing their own patients/appointments). See also
 * {@link CurrentClinic}, which resolves the tenant scope from the same principal.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser resolve() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser authenticatedUser)) {
            throw new IllegalStateException("No authenticated user in the current SecurityContext.");
        }

        return authenticatedUser;
    }
}
