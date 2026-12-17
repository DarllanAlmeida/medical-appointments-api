package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExecutionStateTest {

    @Test
    void emptyStateHasNoSteps() {
        ExecutionState state = ExecutionState.empty();

        assertThat(state.getSteps()).isEmpty();
        assertThat(state.getStepCount()).isZero();
    }

    @Test
    void appendStepReturnsANewInstanceAndLeavesTheOriginalUnchanged() {
        ExecutionState original = ExecutionState.empty();
        ExecutionStep step = new ExecutionStep(
                0, new ToolCall("search_doctors", Map.of()), ToolResult.success(List.of()));

        ExecutionState updated = original.appendStep(step);

        assertThat(original.getSteps()).isEmpty();
        assertThat(updated.getSteps()).containsExactly(step);
        assertThat(updated).isNotSameAs(original);
    }

    @Test
    void theExposedStepsListCannotBeModifiedExternally() {
        ExecutionState state = ExecutionState.empty().appendStep(
                new ExecutionStep(0, new ToolCall("search_doctors", Map.of()), ToolResult.success(List.of())));

        assertThatThrownBy(() -> state.getSteps().add(
                new ExecutionStep(1, new ToolCall("search_doctors", Map.of()), ToolResult.success(List.of()))))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void appendingMultipleStepsPreservesOrder() {
        ExecutionStep step0 = new ExecutionStep(0, new ToolCall("search_doctors", Map.of()), ToolResult.success("a"));
        ExecutionStep step1 = new ExecutionStep(1, new ToolCall("search_doctors", Map.of()), ToolResult.success("b"));

        ExecutionState state = ExecutionState.empty().appendStep(step0).appendStep(step1);

        assertThat(state.getSteps()).containsExactly(step0, step1);
    }
}
