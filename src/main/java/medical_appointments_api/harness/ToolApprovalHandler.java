package medical_appointments_api.harness;

public interface ToolApprovalHandler {

    ToolApprovalDecision decide(ToolApprovalRequest request);
}
