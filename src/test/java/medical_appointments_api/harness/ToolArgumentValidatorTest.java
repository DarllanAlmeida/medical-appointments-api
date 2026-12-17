package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ToolArgumentValidatorTest {

    private final ToolArgumentValidator validator = new ToolArgumentValidator();

    @Test
    void isValidWhenRequiredArgumentIsPresentWithCorrectType() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("patientId", "integer", true));

        List<String> errors = validator.validate(schema, Map.of("patientId", 5));

        assertThat(errors).isEmpty();
    }

    @Test
    void isInvalidWhenRequiredArgumentIsMissing() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("patientId", "integer", true));

        List<String> errors = validator.validate(schema, Map.of());

        assertThat(errors).containsExactly("Missing required argument 'patientId'.");
    }

    @Test
    void isValidWhenOptionalArgumentIsMissing() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("specialtyId", "integer", false));

        List<String> errors = validator.validate(schema, Map.of());

        assertThat(errors).isEmpty();
    }

    @Test
    void isInvalidWhenIntegerArgumentHasWrongType() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("specialtyId", "integer", false));

        List<String> errors = validator.validate(schema, Map.of("specialtyId", "not-a-number"));

        assertThat(errors).containsExactly(
                "Invalid type for argument 'specialtyId': expected integer but got String.");
    }

    @Test
    void isValidWhenIntegerArgumentIsAnInteger() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("specialtyId", "integer", false));

        List<String> errors = validator.validate(schema, Map.of("specialtyId", 10));

        assertThat(errors).isEmpty();
    }

    @Test
    void isValidWhenIntegerArgumentIsALong() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("specialtyId", "integer", false));

        List<String> errors = validator.validate(schema, Map.of("specialtyId", 10L));

        assertThat(errors).isEmpty();
    }

    @Test
    void isValidWhenStringArgumentIsCorrect() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("name", "string", true));

        List<String> errors = validator.validate(schema, Map.of("name", "Ana"));

        assertThat(errors).isEmpty();
    }

    @Test
    void isValidWhenBooleanArgumentIsCorrect() {
        ToolSchema schema = schemaWith(new ToolArgumentSchema("active", "boolean", true));

        List<String> errors = validator.validate(schema, Map.of("active", true));

        assertThat(errors).isEmpty();
    }

    private ToolSchema schemaWith(ToolArgumentSchema argument) {
        return new ToolSchema("test_tool", "A tool used only for validator tests.", List.of(argument));
    }
}
