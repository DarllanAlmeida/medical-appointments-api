package medical_appointments_api.agent;

import medical_appointments_api.harness.InMemoryMemoryStore;
import medical_appointments_api.harness.MemoryEntry;
import medical_appointments_api.harness.MemoryService;
import medical_appointments_api.harness.ToolPermissionPolicy;
import medical_appointments_api.harness.ToolRegistry;
import medical_appointments_api.harness.ToolResult;
import medical_appointments_api.harness.WriteMemoryPermissionPolicy;
import medical_appointments_api.harness.WriteMemoryTool;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Demonstrates the property that motivates Memory V1: unlike ExecutionState (discarded when
 * handle() returns), Memory survives between independent executions of the same user, and is
 * never visible to a different user.
 */
class MemoryIntegrationTest {

    private final List<ToolPermissionPolicy> policies = List.of(new WriteMemoryPermissionPolicy());

    @Test
    void memoryWrittenInOneExecutionIsVisibleInASubsequentExecutionOfTheSameUser() {
        MemoryService memoryService = new MemoryService(new InMemoryMemoryStore());
        ToolRegistry toolRegistry =
                new ToolRegistry(List.of(new WriteMemoryTool(memoryService)), policies, Optional.empty());
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, policies, memoryService);

        Agent agent = mock(Agent.class);
        ToolCall writeCall = new ToolCall("write_memory", Map.of("key", "preferred_time", "value", "afternoon"));

        when(agent.decide(any(), any(), any()))
                .thenReturn(AgentDecision.callTool(writeCall))
                .thenReturn(AgentDecision.finish(ToolResult.success("remembered")))
                .thenReturn(AgentDecision.finish(ToolResult.success("done")));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        // First execution: the Agent decides to remember a preference.
        agentRuntime.handle(new AgentRequest("Recuerda que prefiero las tardes", "patient-1"));

        // Second, independent execution of the SAME user.
        agentRuntime.handle(new AgentRequest("Hola de nuevo", "patient-1"));

        ArgumentCaptor<AgentContext> contextCaptor = ArgumentCaptor.forClass(AgentContext.class);
        verify(agent, times(3)).decide(any(), contextCaptor.capture(), any());

        AgentContext contextSeenOnTheSecondExecution = contextCaptor.getAllValues().get(2);
        assertThat(contextSeenOnTheSecondExecution.getMemory())
                .extracting(MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactly(tuple("preferred_time", "afternoon"));
    }

    @Test
    void twoDifferentUsersDoNotShareMemoryAcrossExecutions() {
        MemoryService memoryService = new MemoryService(new InMemoryMemoryStore());
        ToolRegistry toolRegistry =
                new ToolRegistry(List.of(new WriteMemoryTool(memoryService)), policies, Optional.empty());
        AgentContextManager agentContextManager = new AgentContextManager(toolRegistry, policies, memoryService);

        Agent agent = mock(Agent.class);
        ToolCall writeCall = new ToolCall("write_memory", Map.of("key", "preferred_time", "value", "afternoon"));

        when(agent.decide(any(), any(), any()))
                .thenReturn(AgentDecision.callTool(writeCall))
                .thenReturn(AgentDecision.finish(ToolResult.success("remembered")))
                .thenReturn(AgentDecision.finish(ToolResult.success("done")));

        AgentRuntime agentRuntime = new AgentRuntime(agent, agentContextManager, toolRegistry);

        agentRuntime.handle(new AgentRequest("Recuerda que prefiero las tardes", "patient-1"));
        agentRuntime.handle(new AgentRequest("Hola", "patient-2"));

        ArgumentCaptor<AgentContext> contextCaptor = ArgumentCaptor.forClass(AgentContext.class);
        verify(agent, times(3)).decide(any(), contextCaptor.capture(), any());

        AgentContext contextSeenByTheDifferentUser = contextCaptor.getAllValues().get(2);
        assertThat(contextSeenByTheDifferentUser.getMemory()).isEmpty();
    }
}
