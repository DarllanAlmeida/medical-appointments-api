package medical_appointments_api.dto;

public class UpdateDoctorRequestDTO {

    private String name;
    private String lastName;
    private String email;
    private Boolean active;
    private Long specialtyId;

    public UpdateDoctorRequestDTO() {
    }

    public UpdateDoctorRequestDTO(
            String name,
            String lastName,
            String email,
            Boolean active,
            Long specialtyId) {

        this.name = name;
        this.lastName = lastName;
        this.email = email;
        this.active = active;
        this.specialtyId = specialtyId;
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

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Long getSpecialtyId() {
        return specialtyId;
    }

    public void setSpecialtyId(Long specialtyId) {
        this.specialtyId = specialtyId;
    }
}
