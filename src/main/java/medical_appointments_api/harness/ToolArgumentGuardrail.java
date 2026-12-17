package medical_appointments_api.harness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ToolArgumentGuardrail {

    public List<String> check(ToolSchema schema, Map<String, Object> arguments) {

        List<String> violations = new ArrayList<>();

        for (ToolArgumentSchema argumentSchema : schema.getArguments()) {

            Object value = arguments.get(argumentSchema.getName());

            if (value == null || !(value instanceof Number)) {
                continue;
            }

            long numericValue = ((Number) value).longValue();

            Long minimum = argumentSchema.getMinimum();
            Long maximum = argumentSchema.getMaximum();

            if (minimum != null && numericValue < minimum) {
                violations.add("Argument '" + argumentSchema.getName() + "' value " + numericValue
                        + " violates allowed range: minimum is " + minimum + ".");
            }

            if (maximum != null && numericValue > maximum) {
                violations.add("Argument '" + argumentSchema.getName() + "' value " + numericValue
                        + " violates allowed range: maximum is " + maximum + ".");
            }
        }

        return violations;
    }
}
