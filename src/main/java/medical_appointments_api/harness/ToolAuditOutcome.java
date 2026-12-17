package medical_appointments_api.harness;

public enum ToolAuditOutcome {
    TOOL_NOT_FOUND,
    VALIDATION_FAILED,
    PERMISSION_DENIED,
    GUARDRAIL_BLOCKED,
    APPROVAL_REJECTED,
    SUCCESS,
    EXECUTION_FAILED
}
