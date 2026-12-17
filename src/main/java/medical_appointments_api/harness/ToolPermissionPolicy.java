package medical_appointments_api.harness;

public interface ToolPermissionPolicy {

    ToolPermissionDecision evaluate(Tool tool, ToolContext context);
}
