package medical_appointments_api.agent;

import medical_appointments_api.harness.Tool;
import medical_appointments_api.harness.ToolSchema;

import java.util.List;

public class ToolDefinition {

    private final String name;
    private final String description;
    private final List<ToolArgumentDefinition> arguments;

    public ToolDefinition(String name, String description, List<ToolArgumentDefinition> arguments) {
        this.name = name;
        this.description = description;
        this.arguments = List.copyOf(arguments);
    }

    public static ToolDefinition from(Tool tool) {
        ToolSchema schema = tool.getSchema();

        List<ToolArgumentDefinition> argumentDefinitions = schema.getArguments().stream()
                .map(ToolArgumentDefinition::from)
                .toList();

        return new ToolDefinition(schema.getName(), schema.getDescription(), argumentDefinitions);
    }

    public static List<ToolDefinition> catalogOf(List<Tool> tools) {
        return tools.stream().map(ToolDefinition::from).toList();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<ToolArgumentDefinition> getArguments() {
        return arguments;
    }
}
