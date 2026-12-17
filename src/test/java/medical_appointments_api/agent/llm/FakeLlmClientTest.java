package medical_appointments_api.agent.llm;

import medical_appointments_api.agent.AgentDecision;
import medical_appointments_api.agent.ExecutionState;
import medical_appointments_api.agent.ExecutionStep;
import medical_appointments_api.agent.ToolArgumentDefinition;
import medical_appointments_api.agent.ToolCall;
import medical_appointments_api.agent.ToolDefinition;
import medical_appointments_api.harness.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FakeLlmClientTest {

    private final FakeLlmClient llmClient = new FakeLlmClient();

    private final List<ToolDefinition> availableTools = List.of(
            new ToolDefinition(
                    "search_doctors",
                    "Returns all doctors",
                    List.of(new ToolArgumentDefinition("specialtyId", "integer", false, 1L, null))
            )
    );

    @Test
    void proposesSearchDoctorsWithSpecialtyIdExtractedFromTheMessage() {
        AgentDecision decision = llmClient.decide(
                "Busca médicos de la especialidad 10", availableTools, ExecutionState.empty());

        assertThat(decision.isFinished()).isFalse();
        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
        assertThat(decision.getToolCall().getArguments()).isEqualTo(Map.of("specialtyId", 10L));
    }

    @Test
    void canProposeAnArgumentThatViolatesHarnessRulesBecauseTheModelDoesNotEnforceThem() {
        AgentDecision decision = llmClient.decide(
                "Busca médicos de la especialidad -1", availableTools, ExecutionState.empty());

        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
        assertThat(decision.getToolCall().getArguments()).isEqualTo(Map.of("specialtyId", -1L));
    }

    @Test
    void throwsWhenTheToolItWouldProposeIsNotInTheAvailableToolsCatalog() {
        assertThatThrownBy(() -> llmClient.decide("Busca médicos", List.of(), ExecutionState.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void finishesWithTheLastStepsResultOnceAToolHasAlreadyBeenExecuted() {
        ToolCall toolCall = new ToolCall("search_doctors", Map.of("specialtyId", 10L));
        ToolResult toolResult = ToolResult.success(List.of("Dr. Ana"));
        ExecutionState state = ExecutionState.empty().appendStep(new ExecutionStep(0, toolCall, toolResult));

        AgentDecision decision = llmClient.decide("Busca médicos de la especialidad 10", availableTools, state);

        assertThat(decision.isFinished()).isTrue();
        assertThat(decision.getFinalResult()).isSameAs(toolResult);
    }
}
