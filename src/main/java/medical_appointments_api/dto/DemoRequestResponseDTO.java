package medical_appointments_api.dto;

import java.time.LocalDateTime;

public class DemoRequestResponseDTO {

    private Long id;
    private String name;
    private String clinicName;
    private String email;
    private String phone;
    private boolean consentAccepted;
    private LocalDateTime createdAt;

    public DemoRequestResponseDTO(
            Long id,
            String name,
            String clinicName,
            String email,
            String phone,
            boolean consentAccepted,
            LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.clinicName = clinicName;
        this.email = email;
        this.phone = phone;
        this.consentAccepted = consentAccepted;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getClinicName() {
        return clinicName;
    }

    public void setClinicName(String clinicName) {
        this.clinicName = clinicName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isConsentAccepted() {
        return consentAccepted;
    }

    public void setConsentAccepted(boolean consentAccepted) {
        this.consentAccepted = consentAccepted;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
