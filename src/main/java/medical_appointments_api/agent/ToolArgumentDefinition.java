package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolArgumentSchema;

public class ToolArgumentDefinition {

    private final String name;
    private final String type;
    private final boolean required;
    private final Long minimum;
    private final Long maximum;

    public ToolArgumentDefinition(String name, String type, boolean required, Long minimum, Long maximum) {
        this.name = name;
        this.type = type;
        this.required = required;
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public static ToolArgumentDefinition from(ToolArgumentSchema schema) {
        return new ToolArgumentDefinition(
                schema.getName(),
                schema.getType(),
                schema.isRequired(),
                schema.getMinimum(),
                schema.getMaximum()
        );
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public boolean isRequired() {
        return required;
    }

    public Long getMinimum() {
        return minimum;
    }

    public Long getMaximum() {
        return maximum;
    }
}
