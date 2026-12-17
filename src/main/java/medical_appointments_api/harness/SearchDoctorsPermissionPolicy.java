package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

@Component
public class SearchDoctorsPermissionPolicy implements ToolPermissionPolicy {

    @Override
    public ToolPermissionDecision evaluate(Tool tool, ToolContext context) {

        String invokedBy = context.getInvokedBy();
        boolean isAllowedActor = "doctor".equals(invokedBy) || "patient".equals(invokedBy);
        boolean isSearchDoctorsTool = "search_doctors".equals(tool.getName());

        if (isAllowedActor && isSearchDoctorsTool) {
            return ToolPermissionDecision.ALLOW;
        }

        return ToolPermissionDecision.NOT_APPLICABLE;
    }
}
