package medical_appointments_api.dto;

import medical_appointments_api.entity.AppointmentStatus;

import java.time.LocalDateTime;

public class AppointmentResponseDTO {

    private Long id;
    private Long patientId;
    private Long doctorId;
    private LocalDateTime dateTime;
    private String reason;
    private AppointmentStatus status;

    public AppointmentResponseDTO() {
    }

    public AppointmentResponseDTO(Long id, Long patientId, Long doctorId, LocalDateTime dateTime, String reason, AppointmentStatus status) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.dateTime = dateTime;
        this.reason = reason;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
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
