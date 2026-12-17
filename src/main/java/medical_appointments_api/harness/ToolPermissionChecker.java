package medical_appointments_api.harness;

import java.util.List;

public class ToolPermissionChecker {

    private final List<ToolPermissionPolicy> policies;

    public ToolPermissionChecker(List<ToolPermissionPolicy> policies) {
        this.policies = List.copyOf(policies);
    }

    public boolean isAllowed(Tool tool, ToolContext context) {
        return policies.stream()
                .anyMatch(policy -> policy.evaluate(tool, context) == ToolPermissionDecision.ALLOW);
    }
}
