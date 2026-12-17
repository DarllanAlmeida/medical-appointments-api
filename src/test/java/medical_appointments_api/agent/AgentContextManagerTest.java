package medical_appointments_api.agent;

import medical_appointments_api.harness.AdminPermissionPolicy;
import medical_appointments_api.harness.InMemoryMemoryStore;
import medical_appointments_api.harness.MemoryEntry;
import medical_appointments_api.harness.MemoryService;
import medical_appointments_api.harness.SearchDoctorsPermissionPolicy;
import medical_appointments_api.harness.SearchDoctorsTool;
import medical_appointments_api.harness.Tool;
import medical_appointments_api.harness.ToolPermissionPolicy;
import medical_appointments_api.harness.ToolRegistry;
import medical_appointments_api.harness.ToolSchema;
import medical_appointments_api.service.DoctorService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentContextManagerTest {

    private final List<ToolPermissionPolicy> defaultPolicies =
            List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy());

    @Test
    void adminSeesSearchDoctorsInTheContext() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));
        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        AgentContext context = contextManager.buildContext(new AgentRequest("...", "admin"));

        assertThat(context.getAvailableTools())
                .extracting(ToolDefinition::getName)
                .containsExactly("search_doctors");
    }

    @Test
    void doctorAndPatientSeeSearchDoctorsInTheContext() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));
        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        assertThat(contextManager.buildContext(new AgentRequest("...", "doctor")).getAvailableTools())
                .extracting(ToolDefinition::getName)
                .containsExactly("search_doctors");

        assertThat(contextManager.buildContext(new AgentRequest("...", "patient")).getAvailableTools())
                .extracting(ToolDefinition::getName)
                .containsExactly("search_doctors");
    }

    @Test
    void unauthorizedOrUnknownActorSeesAnEmptyContext() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));
        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        assertThat(contextManager.buildContext(new AgentRequest("...", "stranger")).getAvailableTools()).isEmpty();
        assertThat(contextManager.buildContext(new AgentRequest("...", null)).getAvailableTools()).isEmpty();
    }

    @Test
    void filtersPerToolWhenATooIsNotCoveredByAnyPolicyForTheActor() {
        Tool restrictedTool = mock(Tool.class);
        when(restrictedTool.getName()).thenReturn("restricted_tool");
        when(restrictedTool.getSchema())
                .thenReturn(ToolSchema.withoutArguments("restricted_tool", "Only admins can see this."));

        SearchDoctorsTool searchDoctorsTool = new SearchDoctorsTool(mock(DoctorService.class));

        ToolRegistry toolRegistry = new ToolRegistry(List.of(searchDoctorsTool, restrictedTool));
        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        assertThat(contextManager.buildContext(new AgentRequest("...", "patient")).getAvailableTools())
                .extracting(ToolDefinition::getName)
                .containsExactly("search_doctors");

        assertThat(contextManager.buildContext(new AgentRequest("...", "admin")).getAvailableTools())
                .extracting(ToolDefinition::getName)
                .containsExactlyInAnyOrder("search_doctors", "restricted_tool");
    }

    @Test
    void buildingTheContextNeverExecutesATool() {
        Tool tool = mock(Tool.class);
        when(tool.getName()).thenReturn("search_doctors");
        when(tool.getSchema()).thenReturn(ToolSchema.withoutArguments("search_doctors", "..."));

        ToolRegistry toolRegistry = new ToolRegistry(List.of(tool));
        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        contextManager.buildContext(new AgentRequest("...", "admin"));

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void buildContextIncludesTheMemoryOfTheInvokingActor() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));
        MemoryService memoryService = new MemoryService(new InMemoryMemoryStore());
        memoryService.write("patient", "preferred_time", "afternoon");

        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies, memoryService);

        AgentContext context = contextManager.buildContext(new AgentRequest("...", "patient"));

        assertThat(context.getMemory())
                .extracting(MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactly(tuple("preferred_time", "afternoon"));
    }

    @Test
    void buildContextNeverIncludesAnotherActorsMemory() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));
        MemoryService memoryService = new MemoryService(new InMemoryMemoryStore());
        memoryService.write("patient", "preferred_time", "afternoon");

        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies, memoryService);

        AgentContext context = contextManager.buildContext(new AgentRequest("...", "doctor"));

        assertThat(context.getMemory()).isEmpty();
    }

    @Test
    void buildContextHasEmptyMemoryWhenTheActorHasNeverWrittenAnything() {
        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(mock(DoctorService.class))));

        AgentContextManager contextManager = new AgentContextManager(toolRegistry, defaultPolicies);

        AgentContext context = contextManager.buildContext(new AgentRequest("...", "patient"));

        assertThat(context.getMemory()).isEmpty();
    }
}
