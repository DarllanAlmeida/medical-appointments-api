package medical_appointments_api.dto;

public class DoctorResponseDTO {

    private Long id;
    private String name;
    private String lastName;
    private String email;
    private boolean active;
    private Long specialtyId;

    public DoctorResponseDTO(
            Long id,
            String name,
            String lastName,
            String email,
            boolean active,
            Long specialtyId) {

        this.id = id;
        this.name = name;
        this.lastName = lastName;
        this.email = email;
        this.active = active;
        this.specialtyId = specialtyId;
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

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getSpecialtyId() {
        return specialtyId;
    }

    public void setSpecialtyId(Long specialtyId) {
        this.specialtyId = specialtyId;
    }
}
