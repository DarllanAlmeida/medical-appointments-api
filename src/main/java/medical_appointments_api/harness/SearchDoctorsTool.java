package medical_appointments_api.harness;

import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.service.DoctorService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SearchDoctorsTool implements Tool {

    private final DoctorService doctorService;

    public SearchDoctorsTool(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @Override
    public String getName() {
        return "search_doctors";
    }

    @Override
    public String getDescription() {
        return "Busca medicos registrados en el sistema.";
    }

    @Override
    public ToolSchema getSchema() {
        return new ToolSchema(
                getName(),
                "Returns all doctors",
                List.of(new ToolArgumentSchema("specialtyId", "integer", false, 1L, null))
        );
    }

    @Override
    public ToolResult execute(ToolContext context, Map<String, Object> arguments) {

        Object specialtyIdArgument = arguments.get("specialtyId");

        if (specialtyIdArgument == null) {
            return ToolResult.success(doctorService.getDoctors());
        }

        Long specialtyId = ((Number) specialtyIdArgument).longValue();

        List<DoctorResponseDTO> doctors = doctorService.getDoctorsBySpecialty(specialtyId);

        return ToolResult.success(doctors);
    }
}
