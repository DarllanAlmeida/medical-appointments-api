package medical_appointments_api.harness;

/**
 * Observability port for Tool-level behavior. Lives in {@code harness} (not {@code agent}) so
 * that {@link ToolRegistry} never needs to depend on the agent package: it only knows about the
 * facts of one {@code execute(...)} call, never about the Agent loop that may or may not be
 * driving it.
 */
public interface ToolExecutionObserver {

    void onToolExecuted(ToolExecutionObservation observation);
}
