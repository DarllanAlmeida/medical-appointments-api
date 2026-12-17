package medical_appointments_api.harness;

import java.util.Optional;

public class ToolApprovalGate {

    private final Optional<ToolApprovalHandler> toolApprovalHandler;

    public ToolApprovalGate(Optional<ToolApprovalHandler> toolApprovalHandler) {
        this.toolApprovalHandler = toolApprovalHandler;
    }

    public ToolApprovalDecision evaluate(Tool tool, ToolApprovalRequest request) {

        if (!tool.requiresApproval()) {
            return ToolApprovalDecision.NOT_REQUIRED;
        }

        // Fail-safe: a Tool that requires approval but has no ToolApprovalHandler configured
        // must never execute. This is a misconfiguration, not a genuine business rejection,
        // but it is represented with the same REJECTED outcome to keep the approval model simple.
        return toolApprovalHandler
                .map(handler -> handler.decide(request))
                .orElse(ToolApprovalDecision.REJECTED);
    }
}
