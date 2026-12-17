package medical_appointments_api.dto;

public class UpdatePatientRequestDTO {

    private String name;
    private String lastName;
    private String email;
    private String phone;
    private Boolean active;


    public UpdatePatientRequestDTO() {
    }

    public UpdatePatientRequestDTO(String name, String lastName, String email, String phone, Boolean active) {
        this.name = name;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.active = active;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
