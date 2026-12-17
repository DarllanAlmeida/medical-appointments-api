package medical_appointments_api.agent;

import java.util.ArrayList;
import java.util.List;

/**
 * Operational memory of a single {@code AgentRuntime.handle(...)} call.
 * Not conversational memory, not persisted: it is created empty and discarded once the loop finishes.
 */
public final class ExecutionState {

    private final List<ExecutionStep> steps;

    private ExecutionState(List<ExecutionStep> steps) {
        this.steps = List.copyOf(steps);
    }

    public static ExecutionState empty() {
        return new ExecutionState(List.of());
    }

    public ExecutionState appendStep(ExecutionStep step) {
        List<ExecutionStep> updatedSteps = new ArrayList<>(steps);
        updatedSteps.add(step);
        return new ExecutionState(updatedSteps);
    }

    public List<ExecutionStep> getSteps() {
        return steps;
    }

    public int getStepCount() {
        return steps.size();
    }
}
