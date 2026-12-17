package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

@Component
public class AdminPermissionPolicy implements ToolPermissionPolicy {

    @Override
    public ToolPermissionDecision evaluate(Tool tool, ToolContext context) {

        if ("admin".equals(context.getInvokedBy())) {
            return ToolPermissionDecision.ALLOW;
        }

        return ToolPermissionDecision.NOT_APPLICABLE;
    }
}
