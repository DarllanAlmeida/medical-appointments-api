package medical_appointments_api.exception;

import java.time.LocalDateTime;

public class AppointmentOverlapException extends RuntimeException {

    public AppointmentOverlapException(Long doctorId, LocalDateTime dateTime) {
        super("Doctor with id " + doctorId + " already has an appointment overlapping " + dateTime);
    }
}
