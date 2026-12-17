package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolAuditOutcome;
import medical_appointments_api.harness.ToolExecutionObservation;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryAgentExecutionObserverTest {

    private final InMemoryAgentExecutionObserver observer = new InMemoryAgentExecutionObserver();

    @Test
    void startsEmpty() {
        assertThat(observer.getExecutions()).isEmpty();
        assertThat(observer.getToolObservations()).isEmpty();
    }

    @Test
    void recordsAnExecution() {
        AgentExecution execution = anExecution();

        observer.onExecutionFinished(execution);

        assertThat(observer.getExecutions()).containsExactly(execution);
    }

    @Test
    void recordsAToolObservation() {
        ToolExecutionObservation observation = anObservation();

        observer.onToolExecuted(observation);

        assertThat(observer.getToolObservations()).containsExactly(observation);
    }

    @Test
    void keepsExecutionsAndToolObservationsIndependent() {
        observer.onExecutionFinished(anExecution());

        assertThat(observer.getExecutions()).hasSize(1);
        assertThat(observer.getToolObservations()).isEmpty();
    }

    private AgentExecution anExecution() {
        Instant startedAt = Instant.now();
        return new AgentExecution(
                "exec-1", "patient", startedAt, startedAt.plusMillis(10), AgentExecutionOutcome.COMPLETED, 1);
    }

    private ToolExecutionObservation anObservation() {
        Instant startedAt = Instant.now();
        return new ToolExecutionObservation(
                "exec-1", "req-1", "search_doctors", startedAt, startedAt.plusMillis(5), ToolAuditOutcome.SUCCESS);
    }
}
