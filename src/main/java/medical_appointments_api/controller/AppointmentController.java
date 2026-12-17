package medical_appointments_api.controller;

import jakarta.validation.Valid;
import medical_appointments_api.dto.AppointmentResponseDTO;
import medical_appointments_api.dto.CreateAppointmentRequestDTO;
import medical_appointments_api.dto.UpdateAppointmentRequestDTO;
import medical_appointments_api.service.AppointmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PostMapping
    public ResponseEntity<AppointmentResponseDTO> createAppointment(
            @RequestBody @Valid CreateAppointmentRequestDTO dto){

        AppointmentResponseDTO appointment = appointmentService.createAppointment(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(appointment);
    }

    @GetMapping
    public List<AppointmentResponseDTO> getAppointments(){
        return appointmentService.getAppointments();
    }

    @GetMapping("/{id}")
    public AppointmentResponseDTO getAppointmentById(@PathVariable Long id){
        return appointmentService.getAppointmentById(id);

    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @PatchMapping("/{id}")
    public AppointmentResponseDTO updateAppointment(
            @PathVariable Long id, @RequestBody UpdateAppointmentRequestDTO dto){

        return appointmentService.updateAppointment(id, dto);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long id) {

        appointmentService.deleteAppointment(id);

        return ResponseEntity.noContent().build();
    }

}
