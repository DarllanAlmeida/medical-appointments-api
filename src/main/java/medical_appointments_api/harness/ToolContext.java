package medical_appointments_api.harness;

import java.time.Instant;
import java.util.UUID;

public class ToolContext {

    private final String executionId;
    private final String requestId;
    private final Instant invokedAt;
    private final String invokedBy;

    private ToolContext(String executionId, String requestId, Instant invokedAt, String invokedBy) {
        this.executionId = executionId;
        this.requestId = requestId;
        this.invokedAt = invokedAt;
        this.invokedBy = invokedBy;
    }

    public static ToolContext create() {
        return create(null);
    }

    public static ToolContext create(String invokedBy) {
        return create(UUID.randomUUID().toString(), invokedBy);
    }

    /**
     * @param executionId identifies the whole {@code AgentRuntime.handle(...)} run this Tool call
     *                     belongs to. Callers outside of an Agent execution may pass a freshly
     *                     generated id of their own; each such call is then its own execution of one.
     */
    public static ToolContext create(String executionId, String invokedBy) {
        return new ToolContext(executionId, UUID.randomUUID().toString(), Instant.now(), invokedBy);
    }

    public String getExecutionId() {
        return executionId;
    }

    public String getRequestId() {
        return requestId;
    }

    public Instant getInvokedAt() {
        return invokedAt;
    }

    public String getInvokedBy() {
        return invokedBy;
    }
}
