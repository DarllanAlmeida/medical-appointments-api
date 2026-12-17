package medical_appointments_api.harness;

import java.time.Instant;
import java.util.Map;

public class ToolAuditEvent {

    private final String executionId;
    private final String requestId;
    private final String toolName;
    private final String invokedBy;
    private final Map<String, Object> arguments;
    private final ToolAuditOutcome outcome;
    private final Instant timestamp;

    public ToolAuditEvent(
            String executionId,
            String requestId,
            String toolName,
            String invokedBy,
            Map<String, Object> arguments,
            ToolAuditOutcome outcome,
            Instant timestamp) {

        this.executionId = executionId;
        this.requestId = requestId;
        this.toolName = toolName;
        this.invokedBy = invokedBy;
        this.arguments = Map.copyOf(arguments);
        this.outcome = outcome;
        this.timestamp = timestamp;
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

    public String getInvokedBy() {
        return invokedBy;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }

    public ToolAuditOutcome getOutcome() {
        return outcome;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
