package medical_appointments_api.exception;

public class SpecialtyNotFoundException extends RuntimeException {

    public SpecialtyNotFoundException(Long id) {
        super("Specialty with id " + id + " not found");
    }
}