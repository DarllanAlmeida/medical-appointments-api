package medical_appointments_api.agent;

import medical_appointments_api.harness.SearchDoctorsTool;
import medical_appointments_api.harness.Tool;
import medical_appointments_api.service.DoctorService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ToolDefinitionTest {

    @Test
    void exposesNameDescriptionAndArgumentsFromTheToolSchema() {
        Tool searchDoctorsTool = new SearchDoctorsTool(mock(DoctorService.class));

        ToolDefinition definition = ToolDefinition.from(searchDoctorsTool);

        assertThat(definition.getName()).isEqualTo("search_doctors");
        assertThat(definition.getDescription()).isEqualTo("Returns all doctors");
        assertThat(definition.getArguments()).hasSize(1);

        ToolArgumentDefinition specialtyIdArgument = definition.getArguments().get(0);
        assertThat(specialtyIdArgument.getName()).isEqualTo("specialtyId");
        assertThat(specialtyIdArgument.getType()).isEqualTo("integer");
        assertThat(specialtyIdArgument.isRequired()).isFalse();
        assertThat(specialtyIdArgument.getMinimum()).isEqualTo(1L);
        assertThat(specialtyIdArgument.getMaximum()).isNull();
    }

    @Test
    void buildsACatalogFromAllToolsInTheRegistry() {
        Tool searchDoctorsTool = new SearchDoctorsTool(mock(DoctorService.class));

        List<ToolDefinition> catalog = ToolDefinition.catalogOf(List.of(searchDoctorsTool));

        assertThat(catalog).hasSize(1);
        assertThat(catalog.get(0).getName()).isEqualTo("search_doctors");
    }
}
