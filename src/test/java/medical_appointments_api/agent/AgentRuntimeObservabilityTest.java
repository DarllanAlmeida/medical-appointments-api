package medical_appointments_api.agent;

import medical_appointments_api.harness.AdminPermissionPolicy;
import medical_appointments_api.harness.InMemoryToolAuditLogger;
import medical_appointments_api.harness.SearchDoctorsPermissionPolicy;
import medical_appointments_api.harness.SearchDoctorsTool;
import medical_appointments_api.harness.ToolContext;
import medical_appointments_api.harness.ToolExecutionObservation;
import medical_appointments_api.harness.ToolPermissionPolicy;
import medical_appointments_api.harness.ToolRegistry;
import medical_appointments_api.harness.ToolResult;
import medical_appointments_api.service.DoctorService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Observability counterpart of AgentRuntimeTest: instead of asserting on the functional
 * ToolResult, these tests assert on the AgentExecution/ToolExecutionObservation records emitted
 * alongside it.
 */
class AgentRuntimeObservabilityTest {

    private final List<ToolPermissionPolicy> defaultPolicies =
            List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy());

    @Test
    void agentFinishesImmediatelyWithSuccess_recordsCompletedOutcomeWithZeroSteps() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);
        AgentExecutionObserver observer = mock(AgentExecutionObserver.class);

        AgentRequest request = new AgentRequest("Hola", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolResult finalResult = ToolResult.success("done");

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, 5, observer);
        agentRuntime.handle(request);

        AgentExecution execution = capturedExecution(observer);
        assertThat(execution.getOutcome()).isEqualTo(AgentExecutionOutcome.COMPLETED);
        assertThat(execution.getStepCount()).isZero();
        assertThat(execution.getInvokedBy()).isEqualTo("patient");
        assertThat(execution.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void agentFinishesImmediatelyWithFailure_recordsFailedOutcome() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);
        AgentExecutionObserver observer = mock(AgentExecutionObserver.class);

        AgentRequest request = new AgentRequest("Hola", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolResult finalResult = ToolResult.failure("gave up after tool failure");

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, 5, observer);
        agentRuntime.handle(request);

        AgentExecution execution = capturedExecution(observer);
        assertThat(execution.getOutcome()).isEqualTo(AgentExecutionOutcome.FAILED);
    }

    @Test
    void agentThrows_recordsAgentErrorOutcomeWithZeroSteps() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);
        AgentExecutionObserver observer = mock(AgentExecutionObserver.class);

        AgentRequest request = new AgentRequest("What's the weather?", "patient");
        AgentContext context = new AgentContext(List.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenThrow(new IllegalArgumentException("Unable to determine a Tool"));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, 5, observer);
        agentRuntime.handle(request);

        AgentExecution execution = capturedExecution(observer);
        assertThat(execution.getOutcome()).isEqualTo(AgentExecutionOutcome.AGENT_ERROR);
        assertThat(execution.getStepCount()).isZero();
    }

    @Test
    void maxStepsReached_recordsMaxStepsReachedOutcomeWithFullStepCount() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);
        AgentExecutionObserver observer = mock(AgentExecutionObserver.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(toolCall));
        when(toolRegistry.execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of())))
                .thenReturn(ToolResult.success(List.of()));

        int maxSteps = 3;
        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, maxSteps, observer);
        agentRuntime.handle(request);

        AgentExecution execution = capturedExecution(observer);
        assertThat(execution.getOutcome()).isEqualTo(AgentExecutionOutcome.MAX_STEPS_REACHED);
        assertThat(execution.getStepCount()).isEqualTo(maxSteps);
    }

    @Test
    void doesNotFailExecutionWhenExecutionObserverThrows() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);
        AgentExecutionObserver observer = mock(AgentExecutionObserver.class);
        doThrow(new RuntimeException("observer boom")).when(observer).onExecutionFinished(any());

        AgentRequest request = new AgentRequest("Hola", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolResult finalResult = ToolResult.success("done");

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, 5, observer);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result).isSameAs(finalResult);
    }

    @Test
    void toolObservationsAndAgentExecutionShareTheSameExecutionId() {
        DoctorService doctorService = mock(DoctorService.class);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of());

        InMemoryAgentExecutionObserver sharedObserver = new InMemoryAgentExecutionObserver();
        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                new InMemoryToolAuditLogger(),
                sharedObserver
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime =
                new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry, 5, sharedObserver);

        agentRuntime.handle(new AgentRequest("Busca médicos de la especialidad 10", "patient"));

        assertThat(sharedObserver.getExecutions()).hasSize(1);
        assertThat(sharedObserver.getToolObservations()).hasSize(1);

        AgentExecution execution = sharedObserver.getExecutions().get(0);
        assertThat(execution.getOutcome()).isEqualTo(AgentExecutionOutcome.COMPLETED);
        assertThat(execution.getStepCount()).isEqualTo(1);
        assertThat(sharedObserver.getToolObservations().get(0).getExecutionId())
                .isEqualTo(execution.getExecutionId());
    }

    @Test
    void twoIndependentHandleCallsProduceExecutionsWithDifferentExecutionIds() {
        DoctorService doctorService = mock(DoctorService.class);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of());

        InMemoryAgentExecutionObserver sharedObserver = new InMemoryAgentExecutionObserver();
        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                new InMemoryToolAuditLogger(),
                sharedObserver
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime =
                new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry, 5, sharedObserver);

        agentRuntime.handle(new AgentRequest("Busca médicos de la especialidad 10", "patient"));
        agentRuntime.handle(new AgentRequest("Busca médicos de la especialidad 10", "patient"));

        assertThat(sharedObserver.getExecutions()).hasSize(2);
        Set<String> executionIds = sharedObserver.getExecutions().stream()
                .map(AgentExecution::getExecutionId)
                .collect(Collectors.toSet());
        assertThat(executionIds).hasSize(2);
    }

    @Test
    void concurrentHandleCallsProduceIsolatedExecutionsAndToolObservations() {
        DoctorService doctorService = mock(DoctorService.class);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of());

        InMemoryAgentExecutionObserver sharedObserver = new InMemoryAgentExecutionObserver();
        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                new InMemoryToolAuditLogger(),
                sharedObserver
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime =
                new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry, 5, sharedObserver);

        int concurrentExecutions = 20;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentExecutions);
        CountDownLatch startLatch = new CountDownLatch(1);

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (int i = 0; i < concurrentExecutions; i++) {
            futures.add(CompletableFuture.runAsync(() -> {
                try {
                    startLatch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                agentRuntime.handle(new AgentRequest("Busca médicos de la especialidad 10", "patient"));
            }, executor));
        }

        startLatch.countDown();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        executor.shutdown();

        assertThat(sharedObserver.getExecutions()).hasSize(concurrentExecutions);
        assertThat(sharedObserver.getToolObservations()).hasSize(concurrentExecutions);

        Set<String> executionIds = sharedObserver.getExecutions().stream()
                .map(AgentExecution::getExecutionId)
                .collect(Collectors.toSet());
        assertThat(executionIds).hasSize(concurrentExecutions);

        Set<String> observationExecutionIds = sharedObserver.getToolObservations().stream()
                .map(ToolExecutionObservation::getExecutionId)
                .collect(Collectors.toSet());
        assertThat(observationExecutionIds).isEqualTo(executionIds);
    }

    private AgentExecution capturedExecution(AgentExecutionObserver observer) {
        ArgumentCaptor<AgentExecution> captor = ArgumentCaptor.forClass(AgentExecution.class);
        verify(observer).onExecutionFinished(captor.capture());
        return captor.getValue();
    }
}
