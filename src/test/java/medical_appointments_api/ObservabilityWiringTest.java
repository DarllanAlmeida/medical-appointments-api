package medical_appointments_api;

import medical_appointments_api.agent.AgentExecutionObserver;
import medical_appointments_api.agent.InMemoryAgentExecutionObserver;
import medical_appointments_api.harness.ToolExecutionObserver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that, in the actually running application (real Spring wiring, not a manually built
 * test fixture), AgentRuntime and ToolRegistry are injected with the exact same observer
 * instance. Without this, Tool-level observations and execution-level summaries could end up in
 * two disconnected in-memory stores and never be correlated by executionId.
 */
@SpringBootTest
class ObservabilityWiringTest {

    @Autowired
    private AgentExecutionObserver agentExecutionObserver;

    @Autowired
    private ToolExecutionObserver toolExecutionObserver;

    @Autowired
    private InMemoryAgentExecutionObserver inMemoryAgentExecutionObserver;

    @Test
    void agentRuntimeAndToolRegistryShareTheSameObserverBean() {
        assertThat(agentExecutionObserver).isSameAs(toolExecutionObserver);
        assertThat(agentExecutionObserver).isSameAs(inMemoryAgentExecutionObserver);
    }
}
