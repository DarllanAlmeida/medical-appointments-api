package medical_appointments_api.harness;

import java.util.Map;

public class ToolApprovalRequest {

    private final String toolName;
    private final String requestId;
    private final String invokedBy;
    private final Map<String, Object> arguments;

    public ToolApprovalRequest(String toolName, String requestId, String invokedBy, Map<String, Object> arguments) {
        this.toolName = toolName;
        this.requestId = requestId;
        this.invokedBy = invokedBy;
        this.arguments = Map.copyOf(arguments);
    }

    public static ToolApprovalRequest from(Tool tool, ToolContext context, Map<String, Object> arguments) {
        return new ToolApprovalRequest(tool.getName(), context.getRequestId(), context.getInvokedBy(), arguments);
    }

    public String getToolName() {
        return toolName;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getInvokedBy() {
        return invokedBy;
    }

    public Map<String, Object> getArguments() {
        return arguments;
    }
}
