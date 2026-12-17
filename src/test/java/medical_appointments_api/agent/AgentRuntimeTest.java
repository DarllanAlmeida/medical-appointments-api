package medical_appointments_api.agent;

import medical_appointments_api.dto.DoctorResponseDTO;
import medical_appointments_api.harness.AdminPermissionPolicy;
import medical_appointments_api.harness.InMemoryToolAuditLogger;
import medical_appointments_api.harness.SearchDoctorsPermissionPolicy;
import medical_appointments_api.harness.SearchDoctorsTool;
import medical_appointments_api.harness.ToolAuditEvent;
import medical_appointments_api.harness.ToolContext;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AgentRuntimeTest {

    private final List<ToolPermissionPolicy> defaultPolicies =
            List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy());

    // Test 1 - Finish inmediato: el Agent termina sin llamar a ningun Tool.
    @Test
    void agentFinishesImmediately_toolRegistryNeverExecutesAndDecideIsCalledOnce() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Hola", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolResult finalResult = ToolResult.success("done");

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result).isSameAs(finalResult);
        verify(agent, times(1)).decide(eq(request), eq(context), any(ExecutionState.class));
        verifyNoInteractions(toolRegistry);
    }

    // Test 2 - Un Tool y despues Finish.
    @Test
    void agentCallsOneToolThenFinishes_exactlyOneToolExecutionAndTheStepIsVisibleToTheNextDecision() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos de la especialidad 10", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of("specialtyId", 10L));
        ToolResult toolResult = ToolResult.success(List.of("Dr. Ana"));
        ToolResult finalResult = ToolResult.success(List.of("Dr. Ana"));

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(toolRegistry.execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of("specialtyId", 10L))))
                .thenReturn(toolResult);

        ArgumentCaptor<ExecutionState> stateCaptor = ArgumentCaptor.forClass(ExecutionState.class);
        when(agent.decide(eq(request), eq(context), stateCaptor.capture()))
                .thenReturn(AgentDecision.callTool(toolCall))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result).isSameAs(finalResult);
        verify(agent, times(2)).decide(eq(request), eq(context), any(ExecutionState.class));
        verify(toolRegistry, times(1))
                .execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of("specialtyId", 10L)));

        List<ExecutionState> statesSeenByTheAgent = stateCaptor.getAllValues();
        assertThat(statesSeenByTheAgent.get(0).getSteps()).isEmpty();
        assertThat(statesSeenByTheAgent.get(1).getSteps()).hasSize(1);

        ExecutionStep step = statesSeenByTheAgent.get(1).getSteps().get(0);
        assertThat(step.getToolCall()).isSameAs(toolCall);
        assertThat(step.getToolResult()).isSameAs(toolResult);
    }

    // Test 3 - maxSteps: un Agent que nunca termina no produce un loop infinito.
    @Test
    void agentNeverFinishes_runtimeStopsAtMaxStepsAndReturnsAFailure() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(toolCall));
        when(toolRegistry.execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of())))
                .thenReturn(ToolResult.success(List.of()));

        int maxSteps = 3;
        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, maxSteps);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Max steps").contains(String.valueOf(maxSteps));
        verify(agent, times(maxSteps)).decide(eq(request), eq(context), any(ExecutionState.class));
        verify(toolRegistry, times(maxSteps))
                .execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of()));
    }

    // Test 4 - Un ToolResult.failure no termina el loop automaticamente: se entrega al Agent.
    @Test
    void toolFailureIsFedBackToTheAgentInsteadOfEndingTheExecution() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of());
        ToolResult failureResult = ToolResult.failure("boom");
        ToolResult finalResult = ToolResult.failure("gave up after tool failure");

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(toolRegistry.execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of())))
                .thenReturn(failureResult);

        ArgumentCaptor<ExecutionState> stateCaptor = ArgumentCaptor.forClass(ExecutionState.class);
        when(agent.decide(eq(request), eq(context), stateCaptor.capture()))
                .thenReturn(AgentDecision.callTool(toolCall))
                .thenReturn(AgentDecision.finish(finalResult));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result).isSameAs(finalResult);

        ExecutionState stateSeenOnTheSecondDecision = stateCaptor.getAllValues().get(1);
        assertThat(stateSeenOnTheSecondDecision.getSteps()).hasSize(1);
        assertThat(stateSeenOnTheSecondDecision.getSteps().get(0).getToolResult().isSuccess()).isFalse();
        assertThat(stateSeenOnTheSecondDecision.getSteps().get(0).getToolResult().getErrorMessage())
                .isEqualTo("boom");
    }

    // Test 5 - Una excepcion del Agent termina de inmediato, sin reintentos ni ejecucion de Tools.
    @Test
    void exceptionFromAgentDecideTerminatesImmediatelyWithoutRetryingOrCallingTheRegistry() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("What's the weather?", "patient");
        AgentContext context = new AgentContext(List.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenThrow(new IllegalArgumentException("Unable to determine a Tool"));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(request);

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Unable to determine a Tool");
        verify(agent, times(1)).decide(eq(request), eq(context), any(ExecutionState.class));
        verifyNoInteractions(toolRegistry);
    }

    @Test
    void buildsToolContextFromTheInvokerInTheAgentRequest() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(new ToolCall("search_doctors", Map.of())))
                .thenReturn(AgentDecision.finish(ToolResult.success(List.of())));
        when(toolRegistry.execute(any(), any(), any())).thenReturn(ToolResult.success(List.of()));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);
        agentRuntime.handle(request);

        ArgumentCaptor<ToolContext> contextCaptor = ArgumentCaptor.forClass(ToolContext.class);
        verify(toolRegistry).execute(eq("search_doctors"), contextCaptor.capture(), eq(Map.of()));

        assertThat(contextCaptor.getValue().getInvokedBy()).isEqualTo("patient");
    }

    @Test
    void endToEndRequestFromAuthorizedActorFlowsThroughAllHarnessBarriersAndReachesTheService() {
        DoctorService doctorService = mock(DoctorService.class);
        DoctorResponseDTO doctor = new DoctorResponseDTO(1L, "Ana", "Perez", "ana@test.com", true, 10L);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of(doctor));

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad 10", "patient")
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo(List.of(doctor));
        verify(doctorService).getDoctorsBySpecialty(10L);
    }

    @Test
    void endToEndRequestFromUnauthorizedActorIsBlockedByThePermissionBarrier() {
        DoctorService doctorService = mock(DoctorService.class);

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad 10", "stranger")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Permission denied");
        verifyNoInteractions(doctorService);
    }

    @Test
    void endToEndRequestWithSpecialtyIdBelowMinimumIsBlockedByTheGuardrailBarrier() {
        DoctorService doctorService = mock(DoctorService.class);

        ToolRegistry toolRegistry = new ToolRegistry(List.of(new SearchDoctorsTool(doctorService)));
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(
                new AgentRequest("Busca médicos de la especialidad 0", "patient")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("violates allowed range");
        verifyNoInteractions(doctorService);
    }

    // Test A - Correlacion: dos Tool calls dentro del mismo handle() comparten executionId
    // pero reciben un requestId distinto cada uno.
    @Test
    void twoToolsInTheSameHandleShareTheSameExecutionIdButHaveDifferentRequestIds() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCallA = new ToolCall("search_doctors", Map.of());
        ToolCall toolCallB = new ToolCall("get_doctor_availability", Map.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(toolCallA))
                .thenReturn(AgentDecision.callTool(toolCallB))
                .thenReturn(AgentDecision.finish(ToolResult.success("done")));
        when(toolRegistry.execute(any(), any(), any())).thenReturn(ToolResult.success("ok"));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);
        agentRuntime.handle(request);

        ArgumentCaptor<ToolContext> contextCaptor = ArgumentCaptor.forClass(ToolContext.class);
        verify(toolRegistry, times(2)).execute(any(), contextCaptor.capture(), any());

        List<ToolContext> capturedContexts = contextCaptor.getAllValues();
        assertThat(capturedContexts.get(0).getExecutionId()).isEqualTo(capturedContexts.get(1).getExecutionId());
        assertThat(capturedContexts.get(0).getRequestId()).isNotEqualTo(capturedContexts.get(1).getRequestId());
    }

    // Test B - Correlacion: dos llamadas independientes a handle() generan executionId distintos.
    @Test
    void twoIndependentHandleCallsProduceDifferentExecutionIds() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(toolCall))
                .thenReturn(AgentDecision.finish(ToolResult.success("done")))
                .thenReturn(AgentDecision.callTool(toolCall))
                .thenReturn(AgentDecision.finish(ToolResult.success("done")));
        when(toolRegistry.execute(any(), any(), any())).thenReturn(ToolResult.success("ok"));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        ArgumentCaptor<ToolContext> contextCaptor = ArgumentCaptor.forClass(ToolContext.class);

        agentRuntime.handle(request);
        agentRuntime.handle(request);

        verify(toolRegistry, times(2)).execute(any(), contextCaptor.capture(), any());

        List<ToolContext> capturedContexts = contextCaptor.getAllValues();
        assertThat(capturedContexts.get(0).getExecutionId()).isNotEqualTo(capturedContexts.get(1).getExecutionId());
    }

    // Test E - Correlacion bajo maxSteps: todos los ToolContext de una ejecucion agotada
    // por maxSteps comparten el mismo executionId.
    @Test
    void allToolContextsShareTheSameExecutionIdWhenMaxStepsIsReached() {
        Agent agent = mock(Agent.class);
        AgentContextManager agentContextManager = mock(AgentContextManager.class);
        ToolRegistry toolRegistry = mock(ToolRegistry.class);

        AgentRequest request = new AgentRequest("Busca médicos", "patient");
        AgentContext context = new AgentContext(List.of());
        ToolCall toolCall = new ToolCall("search_doctors", Map.of());

        when(agentContextManager.buildContext(request)).thenReturn(context);
        when(agent.decide(eq(request), eq(context), any(ExecutionState.class)))
                .thenReturn(AgentDecision.callTool(toolCall));
        when(toolRegistry.execute(eq("search_doctors"), any(ToolContext.class), eq(Map.of())))
                .thenReturn(ToolResult.success(List.of()));

        int maxSteps = 3;
        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry, maxSteps);

        agentRuntime.handle(request);

        ArgumentCaptor<ToolContext> contextCaptor = ArgumentCaptor.forClass(ToolContext.class);
        verify(toolRegistry, times(maxSteps)).execute(eq("search_doctors"), contextCaptor.capture(), eq(Map.of()));

        Set<String> executionIdsSeen = contextCaptor.getAllValues().stream()
                .map(ToolContext::getExecutionId)
                .collect(Collectors.toSet());

        assertThat(executionIdsSeen).hasSize(1);
    }

    // Test F - Una excepcion del Agent antes de cualquier ToolCall no genera ningun ToolAuditEvent.
    @Test
    void agentExceptionBeforeAnyToolCallProducesNoAuditEvent() {
        DoctorService doctorService = mock(DoctorService.class);
        InMemoryToolAuditLogger auditLogger = new InMemoryToolAuditLogger();

        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                auditLogger
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

        ToolResult result = agentRuntime.handle(new AgentRequest("What's the weather?", "patient"));

        assertThat(result.isSuccess()).isFalse();
        assertThat(auditLogger.getEvents()).isEmpty();
        verifyNoInteractions(doctorService);
    }

    // Test G - Concurrencia: ejecuciones concurrentes de handle() nunca comparten executionId,
    // sin necesidad de ThreadLocal ni estado mutable compartido (cada handle() genera su propio UUID local).
    @Test
    void concurrentHandleCallsNeverShareAnExecutionId() {
        DoctorService doctorService = mock(DoctorService.class);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of());

        InMemoryToolAuditLogger auditLogger = new InMemoryToolAuditLogger();
        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                auditLogger
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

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

        List<ToolAuditEvent> events = auditLogger.getEvents();
        assertThat(events).hasSize(concurrentExecutions);

        Set<String> executionIds = events.stream()
                .map(ToolAuditEvent::getExecutionId)
                .collect(Collectors.toSet());

        assertThat(executionIds).hasSize(concurrentExecutions);
    }

    // Test H - N ejecuciones secuenciales no producen colisiones de executionId.
    @Test
    void manySequentialHandleCallsNeverCollideOnExecutionId() {
        DoctorService doctorService = mock(DoctorService.class);
        when(doctorService.getDoctorsBySpecialty(10L)).thenReturn(List.of());

        InMemoryToolAuditLogger auditLogger = new InMemoryToolAuditLogger();
        ToolRegistry toolRegistry = new ToolRegistry(
                List.of(new SearchDoctorsTool(doctorService)),
                defaultPolicies,
                Optional.empty(),
                auditLogger
        );
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, defaultPolicies);
        AgentRuntime agentRuntime = new AgentRuntime(new DeterministicAgent(), agentContextManager, toolRegistry);

        int executions = 50;
        for (int i = 0; i < executions; i++) {
            agentRuntime.handle(new AgentRequest("Busca médicos de la especialidad 10", "patient"));
        }

        Set<String> executionIds = auditLogger.getEvents().stream()
                .map(ToolAuditEvent::getExecutionId)
                .collect(Collectors.toSet());

        assertThat(executionIds).hasSize(executions);
    }
}
