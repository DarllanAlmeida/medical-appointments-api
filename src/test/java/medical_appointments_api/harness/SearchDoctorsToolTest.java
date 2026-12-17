package medical_appointments_api.harness;

import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.service.DoctorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SearchDoctorsToolTest {

    private DoctorService doctorService;
    private SearchDoctorsTool searchDoctorsTool;
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        doctorService = mock(DoctorService.class);
        searchDoctorsTool = new SearchDoctorsTool(doctorService);
        toolRegistry = new ToolRegistry(List.of(searchDoctorsTool));
    }

    @Test
    void registersSearchDoctorsToolByName() {
        Optional<Tool> tool = toolRegistry.getTool("search_doctors");

        assertThat(tool).isPresent();
        assertThat(tool.get()).isSameAs(searchDoctorsTool);
        assertThat(toolRegistry.listTools()).containsExactly(searchDoctorsTool);
    }

    @Test
    void doesNotRequireApproval() {
        assertThat(searchDoctorsTool.requiresApproval()).isFalse();
    }

    @Test
    void exposesSchemaWithSpecialtyIdAsOptionalArgument() {
        ToolSchema schema = searchDoctorsTool.getSchema();

        assertThat(schema.getName()).isEqualTo("search_doctors");
        assertThat(schema.getDescription()).isEqualTo("Returns all doctors");
        assertThat(schema.getArguments()).hasSize(1);

        ToolArgumentSchema specialtyIdArgument = schema.getArguments().get(0);
        assertThat(specialtyIdArgument.getName()).isEqualTo("specialtyId");
        assertThat(specialtyIdArgument.getType()).isEqualTo("integer");
        assertThat(specialtyIdArgument.isRequired()).isFalse();
        assertThat(specialtyIdArgument.getMinimum()).isEqualTo(1L);
        assertThat(specialtyIdArgument.getMaximum()).isNull();
    }

    @Test
    void executesSearchDoctorsToolThroughRegistryAndReturnsDoctorsFromServiceWhenNoSpecialtyIdIsGiven() {
        DoctorResponseDTO doctor1 = new DoctorResponseDTO(1L, "Ana", "Perez", "ana@test.com", true, 10L);
        DoctorResponseDTO doctor2 = new DoctorResponseDTO(2L, "Luis", "Gomez", "luis@test.com", false, 20L);
        List<DoctorResponseDTO> expectedDoctors = List.of(doctor1, doctor2);

        when(doctorService.getDoctors()).thenReturn(expectedDoctors);

        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create("doctor"),
                Map.of()
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getErrorMessage()).isNull();
        assertThat(result.getData()).isEqualTo(expectedDoctors);

        verify(doctorService).getDoctors();
        verify(doctorService, never()).getDoctorsBySpecialty(any());
    }

    @Test
    void executesSearchDoctorsToolThroughRegistryAndDelegatesToServiceWhenSpecialtyIdIsGiven() {
        DoctorResponseDTO doctor1 = new DoctorResponseDTO(1L, "Ana", "Perez", "ana@test.com", true, 10L);
        List<DoctorResponseDTO> expectedDoctors = List.of(doctor1);

        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(expectedDoctors);

        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create("patient"),
                Map.of("specialtyId", 10)
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getErrorMessage()).isNull();
        assertThat(result.getData()).isEqualTo(expectedDoctors);

        verify(doctorService).getDoctorsBySpecialty(10L);
        verify(doctorService, never()).getDoctors();
    }

    @Test
    void executesSearchDoctorsToolWhenSpecialtyIdEqualsMinimum() {
        DoctorResponseDTO doctor1 = new DoctorResponseDTO(1L, "Ana", "Perez", "ana@test.com", true, 1L);
        List<DoctorResponseDTO> expectedDoctors = List.of(doctor1);

        when(doctorService.getDoctorsBySpecialty(1L)).thenReturn(expectedDoctors);

        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create("patient"),
                Map.of("specialtyId", 1)
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo(expectedDoctors);

        verify(doctorService).getDoctorsBySpecialty(1L);
    }

    @Test
    void returnsFailureWhenSpecialtyIdIsBelowMinimum() {
        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create("patient"),
                Map.of("specialtyId", 0)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage())
                .isEqualTo("Argument 'specialtyId' value 0 violates allowed range: minimum is 1.");
        assertThat(result.getData()).isNull();

        verifyNoInteractions(doctorService);
    }

    @Test
    void returnsFailureWhenSpecialtyIdIsNegative() {
        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create("patient"),
                Map.of("specialtyId", -1)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage())
                .isEqualTo("Argument 'specialtyId' value -1 violates allowed range: minimum is 1.");
        assertThat(result.getData()).isNull();

        verifyNoInteractions(doctorService);
    }

    @Test
    void returnsFailureWhenSpecialtyIdHasInvalidType() {
        ToolResult result = toolRegistry.execute(
                "search_doctors",
                ToolContext.create(),
                Map.of("specialtyId", "not-a-number")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage())
                .isEqualTo("Invalid type for argument 'specialtyId': expected integer but got String.");
        assertThat(result.getData()).isNull();

        verifyNoInteractions(doctorService);
    }
}
