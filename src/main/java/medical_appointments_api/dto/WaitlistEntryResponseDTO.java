package medical_appointments_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class WaitlistEntryResponseDTO {

    private Long id;
    private Long patientId;
    private Long doctorId;
    private String reason;
    private LocalDate preferredDate;
    private LocalDateTime createdAt;

    public WaitlistEntryResponseDTO(
            Long id,
            Long patientId,
            Long doctorId,
            String reason,
            LocalDate preferredDate,
            LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.reason = reason;
        this.preferredDate = preferredDate;
        this.createdAt = createdAt;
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

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDate getPreferredDate() {
        return preferredDate;
    }

    public void setPreferredDate(LocalDate preferredDate) {
        this.preferredDate = preferredDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
