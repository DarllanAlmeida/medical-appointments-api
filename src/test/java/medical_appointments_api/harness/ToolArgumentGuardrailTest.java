package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ToolArgumentGuardrailTest {

    private final ToolArgumentGuardrail guardrail = new ToolArgumentGuardrail();

    @Test
    void isValidWhenIntegerIsAboveMinimum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, null));

        List<String> violations = guardrail.check(schema, Map.of("value", 10));

        assertThat(violations).isEmpty();
    }

    @Test
    void isValidWhenIntegerEqualsMinimum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, null));

        List<String> violations = guardrail.check(schema, Map.of("value", 1));

        assertThat(violations).isEmpty();
    }

    @Test
    void isInvalidWhenIntegerIsBelowMinimum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, null));

        List<String> violations = guardrail.check(schema, Map.of("value", 0));

        assertThat(violations).containsExactly(
                "Argument 'value' value 0 violates allowed range: minimum is 1.");
    }

    @Test
    void isValidWhenIntegerIsWithinMinimumAndMaximum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, 100L));

        List<String> violations = guardrail.check(schema, Map.of("value", 50));

        assertThat(violations).isEmpty();
    }

    @Test
    void isValidWhenIntegerEqualsMaximum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, 100L));

        List<String> violations = guardrail.check(schema, Map.of("value", 100));

        assertThat(violations).isEmpty();
    }

    @Test
    void isInvalidWhenIntegerIsAboveMaximum() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, 100L));

        List<String> violations = guardrail.check(schema, Map.of("value", 101));

        assertThat(violations).containsExactly(
                "Argument 'value' value 101 violates allowed range: maximum is 100.");
    }

    @Test
    void isValidWhenNoMinimumOrMaximumAreDeclared() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false));

        List<String> violations = guardrail.check(schema, Map.of("value", -1000));

        assertThat(violations).isEmpty();
    }

    @Test
    void ignoresNonNumericValuesBecauseTypeIsAlreadyTheValidatorsResponsibility() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("value", "integer", false, 1L, null));

        List<String> violations = guardrail.check(schema, Map.of("value", "not-a-number"));

        assertThat(violations).isEmpty();
    }

    private ToolSchema schemaWith(ToolArgumentSchema argument) {
        return new ToolSchema("test_tool", "A tool used only for guardrail tests.", List.of(argument));
    }
}
