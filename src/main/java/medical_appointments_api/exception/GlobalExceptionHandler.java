package medical_appointments_api.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        ErrorResponse errorResponse = new ErrorResponse(
                400,
                "Validation failed",
                errors
        );

        return ResponseEntity
                .badRequest()
                .body(errorResponse);
    }


    @ExceptionHandler({
            SpecialtyNotFoundException.class,
            DoctorNotFoundException.class,
            PatientNotFoundException.class,
            AppointmentNotFoundException.class
    })
    public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {

        ErrorResponse errorResponse = new ErrorResponse(
                404,
                ex.getMessage()
        );

        return ResponseEntity
                .status(404)
                .body(errorResponse);
    }

    @ExceptionHandler({AppointmentOverlapException.class, InactiveAppointmentResourceException.class})
    public ResponseEntity<ErrorResponse> handleAppointmentConflict(RuntimeException ex) {

        ErrorResponse errorResponse = new ErrorResponse(
                409,
                ex.getMessage()
        );

        return ResponseEntity
                .status(409)
                .body(errorResponse);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidToken(InvalidTokenException ex) {

        ErrorResponse errorResponse = new ErrorResponse(
                401,
                ex.getMessage()
        );

        return ResponseEntity
                .status(401)
                .body(errorResponse);
    }

    // Deliberately returns a fixed message regardless of the underlying reason (bad password,
    // unknown email, disabled user) so login responses never reveal which one it was.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(AuthenticationException ex) {

        ErrorResponse errorResponse = new ErrorResponse(
                401,
                "Invalid email or password."
        );

        return ResponseEntity
                .status(401)
                .body(errorResponse);
    }
}
