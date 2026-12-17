package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Writes one key/value fact to the invoking actor's own memory. A mutating action, so it goes
 * through ToolRegistry's full pipeline (validation, permission, guardrail, approval, audit,
 * observability) like any other Tool; it contains no business logic of its own beyond delegating
 * to MemoryService.
 */
@Component
public class WriteMemoryTool implements Tool {

    private final MemoryService memoryService;

    public WriteMemoryTool(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    @Override
    public String getName() {
        return "write_memory";
    }

    @Override
    public String getDescription() {
        return "Guarda un dato clave-valor en la memoria del actor que invoca, para reutilizarlo en futuras ejecuciones.";
    }

    @Override
    public ToolSchema getSchema() {
        return new ToolSchema(
                getName(),
                "Writes a key/value fact to the invoking actor's own memory.",
                List.of(
                        new ToolArgumentSchema("key", "string", true),
                        new ToolArgumentSchema("value", "string", true)
                )
        );
    }

    @Override
    public ToolResult execute(ToolContext context, Map<String, Object> arguments) {
        String key = (String) arguments.get("key");
        String value = (String) arguments.get("value");

        memoryService.write(context.getInvokedBy(), key, value);

        return ToolResult.success(true);
    }
}
