package medical_appointments_api.agent.llm;

import medical_appointments_api.agent.Agent;
import medical_appointments_api.agent.AgentContext;
import medical_appointments_api.agent.AgentContextManager;
import medical_appointments_api.agent.AgentDecision;
import medical_appointments_api.agent.AgentRequest;
import medical_appointments_api.agent.AgentRuntime;
import medical_appointments_api.agent.ExecutionState;
import medical_appointments_api.agent.ToolCall;
import medical_appointments_api.agent.ToolDefinition;
import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.harness.AdminPermissionPolicy;
import medical_appointments_api.harness.SearchDoctorsPermissionPolicy;
import medical_appointments_api.harness.SearchDoctorsTool;
import medical_appointments_api.harness.ToolPermissionPolicy;
import medical_appointments_api.harness.ToolRegistry;
import medical_appointments_api.harness.ToolResult;
import medical_appointments_api.service.DoctorService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LlmAgentTest {

    private final List<ToolPermissionPolicy> defaultPolicies =
            List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy());

    @Test
    void decidesByDelegatingToTheLlmClientWithTheToolsFromTheContextAndTheExecutionState() {
        LlmClient llmClient = mock(LlmClient.class);
        List<ToolDefinition> availableTools = List.of(
                new ToolDefinition("search_doctors", "Returns all doctors", List.of())
        );
        AgentContext context = new AgentContext(availableTools);
        AgentRequest request = new AgentRequest("Busca médicos de la especialidad 10", "patient");
        ExecutionState executionState = ExecutionState.empty();
        AgentDecision expectedDecision =
                AgentDecision.callTool(new ToolCall("search_doctors", Map.of("specialtyId", 10L)));

        when(llmClient.decide(request.getMessage(), availableTools, executionState)).thenReturn(expectedDecision);

        Agent llmAgent = new LlmAgent(llmClient);
        AgentDecision decision = llmAgent.decide(request, context, executionState);

        assertThat(decision).isSameAs(expectedDecision);
        verify(llmClient).decide(request.getMessage(), availableTools, executionState);
    }

    @Test
    void endToEndRequestFlowsFromLlmProposalThroughAllHarnessBarriersToTheService() {
        DoctorService doctorService = mock(DoctorService.class);
        DoctorResponseDTO doctor = new DoctorResponseDTO(1L, "Ana", "Perez", "ana@test.com", true, 10L);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of(doctor));

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        Agent llmAgent = new LlmAgent(new FakeLlmClient());
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(llmAgent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad 10", "patient")
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo(List.of(doctor));
        verify(doctorService).getDoctorsBySpecialty(10L);
    }

    @Test
    void llmProposingANegativeSpecialtyIdIsBlockedByTheGuardrailAndNeverReachesTheTool() {
        DoctorService doctorService = mock(DoctorService.class);

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        Agent llmAgent = new LlmAgent(new FakeLlmClient());
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(llmAgent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad -1", "patient")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("violates allowed range");
        verifyNoInteractions(doctorService);
    }

    @Test
    void unauthorizedActorNeverSeesSearchDoctorsInItsContextSoTheAgentCannotEvenProposeIt() {
        DoctorService doctorService = mock(DoctorService.class);

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        Agent llmAgent = new LlmAgent(new FakeLlmClient());
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(llmAgent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad 10", "stranger")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Unable to propose a ToolCall");
        verifyNoInteractions(doctorService);
    }
}
