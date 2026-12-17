package medical_appointments_api.exception;

public class PatientNotFoundException extends RuntimeException{

    public PatientNotFoundException(Long id){
        super("Patient with id " + id + " not found");
    }
}
