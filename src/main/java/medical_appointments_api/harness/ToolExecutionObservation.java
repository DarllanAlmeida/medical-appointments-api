package medical_appointments_api.harness;

import java.time.Duration;
import java.time.Instant;

/**
 * Performance/behavior record of one complete {@link ToolRegistry#execute} call: how long the
 * whole barrier pipeline (Validation, Permission, Guardrail, Approval, Tool.execute()) took and
 * how it ended. Distinct from {@link ToolAuditEvent}, which is the compliance-oriented record of
 * what was attempted (including arguments); this type exists to measure and understand behavior,
 * not to audit it.
 */
public class ToolExecutionObservation {

    private final String executionId;
    private final String requestId;
    private final String toolName;
    private final Instant startedAt;
    private final Instant finishedAt;
    private final ToolAuditOutcome outcome;

    public ToolExecutionObservation(
            String executionId,
            String requestId,
            String toolName,
            Instant startedAt,
            Instant finishedAt,
            ToolAuditOutcome outcome) {

        this.executionId = executionId;
        this.requestId = requestId;
        this.toolName = toolName;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.outcome = outcome;
    }

    public String getExecutionId() {
        return executionId;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getToolName() {
        return toolName;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public ToolAuditOutcome getOutcome() {
        return outcome;
    }

    public Duration getDuration() {
        return Duration.between(startedAt, finishedAt);
    }
}
