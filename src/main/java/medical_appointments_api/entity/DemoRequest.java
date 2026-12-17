package medical_appointments_api.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

// A lead captured from the public landing page's "Solicitar demo" form. Deliberately not
// clinic-scoped: whoever submits this doesn't have a clinic in the system yet, so there is no
// CurrentClinic to attach it to - unlike every other entity in this codebase.
@Entity
public class DemoRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String clinicName;
    private String email;
    private String phone;
    private boolean consentAccepted;
    private LocalDateTime createdAt;

    public DemoRequest() {
    }

    public DemoRequest(String name, String clinicName, String email, String phone, boolean consentAccepted) {
        this.name = name;
        this.clinicName = clinicName;
        this.email = email;
        this.phone = phone;
        this.consentAccepted = consentAccepted;
        this.createdAt = LocalDateTime.now();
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
