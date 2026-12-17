package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeterministicAgentTest {

    private final DeterministicAgent agent = new DeterministicAgent();
    private final AgentContext emptyContext = new AgentContext(List.of());

    @Test
    void decidesSearchDoctorsWithSpecialtyIdWhenRequestMentionsANumber() {
        AgentRequest request = new AgentRequest("Busca médicos de la especialidad 10", "patient");

        AgentDecision decision = agent.decide(request, emptyContext, ExecutionState.empty());

        assertThat(decision.isFinished()).isFalse();
        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
        assertThat(decision.getToolCall().getArguments()).isEqualTo(Map.of("specialtyId", 10L));
    }

    @Test
    void decidesSearchDoctorsWithoutSpecialtyIdWhenRequestDoesNotMentionANumber() {
        AgentRequest request = new AgentRequest("Busca médicos", "patient");

        AgentDecision decision = agent.decide(request, emptyContext, ExecutionState.empty());

        assertThat(decision.isFinished()).isFalse();
        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
        assertThat(decision.getToolCall().getArguments()).isEmpty();
    }

    @Test
    void recognizesTheWordDoctorAsWellAsMedico() {
        AgentRequest request = new AgentRequest("Find doctors for specialty 5", "patient");

        AgentDecision decision = agent.decide(request, emptyContext, ExecutionState.empty());

        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
        assertThat(decision.getToolCall().getArguments()).isEqualTo(Map.of("specialtyId", 5L));
    }

    @Test
    void throwsWhenItCannotDetermineATool() {
        AgentRequest request = new AgentRequest("What's the weather today?", "patient");

        assertThatThrownBy(() -> agent.decide(request, emptyContext, ExecutionState.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ignoresTheContextAndStillDecidesSearchDoctors() {
        AgentRequest request = new AgentRequest("Busca médicos de la especialidad 10", "patient");
        AgentContext contextWithoutSearchDoctors = new AgentContext(List.of());

        AgentDecision decision = agent.decide(request, contextWithoutSearchDoctors, ExecutionState.empty());

        assertThat(decision.getToolCall().getToolName()).isEqualTo("search_doctors");
    }

    @Test
    void finishesWithTheLastStepsResultOnceAToolHasAlreadyBeenExecuted() {
        AgentRequest request = new AgentRequest("Busca médicos de la especialidad 10", "patient");
        ToolCall toolCall = new ToolCall("search_doctors", Map.of("specialtyId", 10L));
        ToolResult toolResult = ToolResult.success(List.of("Dr. Ana"));
        ExecutionState state = ExecutionState.empty().appendStep(new ExecutionStep(0, toolCall, toolResult));

        AgentDecision decision = agent.decide(request, emptyContext, state);

        assertThat(decision.isFinished()).isTrue();
        assertThat(decision.getFinalResult()).isSameAs(toolResult);
    }
}
