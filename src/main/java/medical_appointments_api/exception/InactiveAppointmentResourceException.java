package medical_appointments_api.exception;

/**
 * Thrown when creating a new appointment against a Patient or Doctor that has been soft-deleted
 * (active = false). Only applies to creation - an existing appointment must stay editable even
 * after its doctor/patient is later deactivated, so this is never thrown from updateAppointment.
 */
public class InactiveAppointmentResourceException extends RuntimeException {

    public InactiveAppointmentResourceException(String resourceType, Long id) {
        super(resourceType + " with id " + id + " is inactive and cannot be booked for a new appointment.");
    }
}
