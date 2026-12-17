package medical_appointments_api.exception;

public class DoctorNotFoundException extends RuntimeException {

    public DoctorNotFoundException(Long id) {
        super("Doctor with id " + id + " not found");
    }
}
