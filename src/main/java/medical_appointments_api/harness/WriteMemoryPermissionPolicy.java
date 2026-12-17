package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

/**
 * Any identified actor may write to write_memory: it always writes to the invoking actor's own
 * memory (there is no argument for "whose memory"), so there is no cross-user write to guard
 * against here — only anonymous (invokedBy == null) actors are denied.
 */
@Component
public class WriteMemoryPermissionPolicy implements ToolPermissionPolicy {

    @Override
    public ToolPermissionDecision evaluate(Tool tool, ToolContext context) {

        boolean isWriteMemoryTool = "write_memory".equals(tool.getName());
        boolean hasKnownActor = context.getInvokedBy() != null;

        if (isWriteMemoryTool && hasKnownActor) {
            return ToolPermissionDecision.ALLOW;
        }

        return ToolPermissionDecision.NOT_APPLICABLE;
    }
}
