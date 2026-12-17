package medical_appointments_api.dto;
import jakarta.validation.constraints.NotBlank;


public class CreateSpecialtyRequestDTO {

    @NotBlank(message = "El nombre es obligatorio")
    private String name;
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
