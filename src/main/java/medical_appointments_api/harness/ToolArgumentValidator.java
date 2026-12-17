package medical_appointments_api.harness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ToolArgumentValidator {

    public List<String> validate(ToolSchema schema, Map<String, Object> arguments) {

        List<String> errors = new ArrayList<>();

        for (ToolArgumentSchema argumentSchema : schema.getArguments()) {

            String name = argumentSchema.getName();
            Object value = arguments.get(name);

            if (value == null) {
                if (argumentSchema.isRequired()) {
                    errors.add("Missing required argument '" + name + "'.");
                }
                continue;
            }

            if (!matchesType(value, argumentSchema.getType())) {
                errors.add("Invalid type for argument '" + name + "': expected "
                        + argumentSchema.getType() + " but got " + value.getClass().getSimpleName() + ".");
            }
        }

        return errors;
    }

    private boolean matchesType(Object value, String type) {
        return switch (type) {
            case "integer" -> value instanceof Number;
            case "string" -> value instanceof String;
            case "boolean" -> value instanceof Boolean;
            default -> true;
        };
    }
}
