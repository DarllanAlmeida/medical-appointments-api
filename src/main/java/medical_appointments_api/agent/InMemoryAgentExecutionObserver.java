package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolExecutionObservation;
import medical_appointments_api.harness.ToolExecutionObserver;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Default in-memory observer for both observability levels. Lives in {@code agent} (allowed to
 * depend on {@code harness}) so that a single shared instance can be injected into both
 * {@link AgentRuntime} (as an {@link AgentExecutionObserver}) and
 * {@link medical_appointments_api.harness.ToolRegistry} (as a {@link ToolExecutionObserver}),
 * letting Tool-level observations and execution-level summaries be correlated under the same
 * executionId. For tests, dev inspection, and demonstrating the concept only: no external sink.
 * <p>
 * Annotated {@code @Component} so Spring registers exactly one singleton bean that satisfies
 * both interfaces, letting AgentRuntime and ToolRegistry be autowired with the same instance.
 */
@Component
public class InMemoryAgentExecutionObserver implements AgentExecutionObserver, ToolExecutionObserver {

    private final List<AgentExecution> executions = new CopyOnWriteArrayList<>();
    private final List<ToolExecutionObservation> toolObservations = new CopyOnWriteArrayList<>();

    @Override
    public void onExecutionFinished(AgentExecution execution) {
        executions.add(execution);
    }

    @Override
    public void onToolExecuted(ToolExecutionObservation observation) {
        toolObservations.add(observation);
    }

    public List<AgentExecution> getExecutions() {
        return List.copyOf(executions);
    }

    public List<ToolExecutionObservation> getToolObservations() {
        return List.copyOf(toolObservations);
    }
}
