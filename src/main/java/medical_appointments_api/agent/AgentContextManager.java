package medical_appointments_api.agent;

import medical_appointments_api.harness.InMemoryMemoryStore;
import medical_appointments_api.harness.MemoryEntry;
import medical_appointments_api.harness.MemoryService;
import medical_appointments_api.harness.ToolContext;
import medical_appointments_api.harness.ToolPermissionChecker;
import medical_appointments_api.harness.ToolPermissionPolicy;
import medical_appointments_api.harness.ToolRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AgentContextManager {

    private final ToolRegistry toolRegistry;
    private final ToolPermissionChecker toolPermissionChecker;
    private final MemoryService memoryService;

    public AgentContextManager(ToolRegistry toolRegistry, List<ToolPermissionPolicy> toolPermissionPolicies) {
        this(toolRegistry, toolPermissionPolicies, new MemoryService(new InMemoryMemoryStore()));
    }

    /**
     * The constructor Spring actually wires: requires a MemoryService bean so that, in the
     * running application, the same shared memory that WriteMemoryTool writes to is the one
     * read back here.
     */
    @Autowired
    public AgentContextManager(
            ToolRegistry toolRegistry,
            List<ToolPermissionPolicy> toolPermissionPolicies,
            MemoryService memoryService) {
        this.toolRegistry = toolRegistry;
        this.toolPermissionChecker = new ToolPermissionChecker(toolPermissionPolicies);
        this.memoryService = memoryService;
    }

    public AgentContext buildContext(AgentRequest request) {

        ToolContext toolContext = ToolContext.create(request.getInvokedBy());

        List<ToolDefinition> availableTools = toolRegistry.listTools().stream()
                .filter(tool -> toolPermissionChecker.isAllowed(tool, toolContext))
                .map(ToolDefinition::from)
                .toList();

        List<MemoryEntry> memory = memoryService.read(request.getInvokedBy());

        return new AgentContext(availableTools, memory);
    }
}
