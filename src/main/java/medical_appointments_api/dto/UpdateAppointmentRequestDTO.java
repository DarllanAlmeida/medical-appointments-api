package medical_appointments_api.dto;

import medical_appointments_api.entity.AppointmentStatus;

import java.time.LocalDateTime;

public class UpdateAppointmentRequestDTO {

    private LocalDateTime dateTime;
    private String reason;
    private AppointmentStatus status;

    public UpdateAppointmentRequestDTO() {
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }
}
