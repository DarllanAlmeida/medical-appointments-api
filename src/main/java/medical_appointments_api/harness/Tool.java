package medical_appointments_api.harness;

import java.util.Map;

public interface Tool {

    String getName();

    String getDescription();

    ToolSchema getSchema();

    default boolean requiresApproval() {
        return false;
    }

    ToolResult execute(ToolContext context, Map<String, Object> arguments);
}
