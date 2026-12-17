package medical_appointments_api.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * The single place every service resolves "which clinic is this request for" from. Every one of
 * the 4 resource services must call this instead of ever accepting a clinicId from the client.
 */
public final class CurrentClinic {

    private CurrentClinic() {
    }

    public static Long resolveClinicId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser authenticatedUser)) {
            throw new IllegalStateException("No authenticated clinic in the current SecurityContext.");
        }

        return authenticatedUser.getClinicId();
    }
}
