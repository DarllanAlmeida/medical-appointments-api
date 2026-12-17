package medical_appointments_api.security;

import medical_appointments_api.entity.UserRole;

/**
 * The principal set on the SecurityContext by JwtAuthenticationFilter for every authenticated
 * request. clinicId is the single source of truth every service must use to scope its data — it
 * is only ever populated from a validated JWT, never from a client-supplied request parameter.
 */
public class AuthenticatedUser {

    private final Long clinicId;
    private final String email;
    private final UserRole role;
    private final Long doctorId;

    public AuthenticatedUser(Long clinicId, String email, UserRole role, Long doctorId) {
        this.clinicId = clinicId;
        this.email = email;
        this.role = role;
        this.doctorId = doctorId;
    }

    public Long getClinicId() {
        return clinicId;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    /**
     * The Doctor record this user is linked to, or null if they aren't one (ADMIN/RECEPTIONIST,
     * or a DOCTOR-role user not yet linked to a Doctor row).
     */
    public Long getDoctorId() {
        return doctorId;
    }
}
