package medical_appointments_api.harness;

public class ToolArgumentSchema {

    private final String name;
    private final String type;
    private final boolean required;
    private final Long minimum;
    private final Long maximum;

    public ToolArgumentSchema(String name, String type, boolean required) {
        this(name, type, required, null, null);
    }

    public ToolArgumentSchema(String name, String type, boolean required, Long minimum, Long maximum) {
        this.name = name;
        this.type = type;
        this.required = required;
        this.minimum = minimum;
        this.maximum = maximum;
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
