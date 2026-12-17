package medical_appointments_api.agent;

import java.time.Duration;
import java.time.Instant;

/**
 * Performance/behavior summary of one complete {@code AgentRuntime.handle(...)} run: identity,
 * timing, outcome and shape (step count). Built exactly once, at the end of the run.
 * <p>
 * Distinct from {@link ExecutionState}: ExecutionState is the operational memory the Agent reads
 * to decide its next step while the loop is still in flight; AgentExecution is a finished value
 * for whoever observes the system from the outside, once the run is over.
 */
public class AgentExecution {

    private final String executionId;
    private final String invokedBy;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final AgentExecutionOutcome outcome;
    private final int stepCount;

    public AgentExecution(
            String executionId,
            String invokedBy,
            Instant startedAt,
            Instant finishedAt,
            AgentExecutionOutcome outcome,
            int stepCount) {

        this.executionId = executionId;
        this.invokedBy = invokedBy;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.outcome = outcome;
        this.stepCount = stepCount;
    }

    public String getExecutionId() {
        return executionId;
    }

    public String getInvokedBy() {
        return invokedBy;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public AgentExecutionOutcome getOutcome() {
        return outcome;
    }

    public int getStepCount() {
        return stepCount;
    }

    public Duration getDuration() {
        return Duration.between(startedAt, finishedAt);
    }
}
