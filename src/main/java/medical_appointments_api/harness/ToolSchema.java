package medical_appointments_api.harness;

import java.util.List;

public class ToolSchema {

    private final String name;
    private final String description;
    private final List<ToolArgumentSchema> arguments;

    public ToolSchema(String name, String description, List<ToolArgumentSchema> arguments) {
        this.name = name;
        this.description = description;
        this.arguments = List.copyOf(arguments);
    }

    public static ToolSchema withoutArguments(String name, String description) {
        return new ToolSchema(name, description, List.of());
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<ToolArgumentSchema> getArguments() {
        return arguments;
    }
}
