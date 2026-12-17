package medical_appointments_api.agent;

/**
 * Observability port for execution-level behavior. Lives in {@code agent} (not {@code harness})
 * since {@link AgentExecution} is an agent-loop concept; {@code agent} is already allowed to
 * depend on {@code harness}, never the other way around.
 */
public interface AgentExecutionObserver {

    void onExecutionFinished(AgentExecution execution);
}
