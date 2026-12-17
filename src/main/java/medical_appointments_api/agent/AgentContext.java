package medical_appointments_api.agent;

import medical_appointments_api.harness.MemoryEntry;

import java.util.List;

public class AgentContext {

    private final List<ToolDefinition> availableTools;
    private final List<MemoryEntry> memory;

    public AgentContext(List<ToolDefinition> availableTools) {
        this(availableTools, List.of());
    }

    public AgentContext(List<ToolDefinition> availableTools, List<MemoryEntry> memory) {
        this.availableTools = List.copyOf(availableTools);
        this.memory = List.copyOf(memory);
    }

    public List<ToolDefinition> getAvailableTools() {
        return availableTools;
    }

    public List<MemoryEntry> getMemory() {
        return memory;
    }
}
