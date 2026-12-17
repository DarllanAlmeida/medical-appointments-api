package medical_appointments_api.harness;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Mirrors ToolRegistryAuditTest, one level down: instead of asserting on the audit trail, these
 * tests assert on the parallel ToolExecutionObservation emitted at the same seven outcome
 * branches of ToolRegistry.execute(...).
 */
class ToolRegistryObservabilityTest {

    private Tool tool;
    private ToolApprovalHandler toolApprovalHandler;
    private ToolExecutionObserver toolExecutionObserver;
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        tool = mock(Tool.class);
        when(tool.getName()).thenReturn("generic_tool");
        when(tool.getSchema()).thenReturn(new ToolSchema(
                "generic_tool",
                "A generic tool used only to test ToolRegistry's observability behavior.",
                List.of(new ToolArgumentSchema("requiredArg", "integer", true, 1L, null))
        ));

        toolApprovalHandler = mock(ToolApprovalHandler.class);
        toolExecutionObserver = mock(ToolExecutionObserver.class);

        toolRegistry = new ToolRegistry(
                List.of(tool),
                List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy()),
                Optional.of(toolApprovalHandler),
                new InMemoryToolAuditLogger(),
                toolExecutionObserver
        );
    }

    @Test
    void observesToolNotFound() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("missing_tool", context, Map.of());

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.TOOL_NOT_FOUND);
        assertThat(observation.getToolName()).isEqualTo("missing_tool");
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getRequestId()).isEqualTo(context.getRequestId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void observesValidationFailed() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of());

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.VALIDATION_FAILED);
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void observesPermissionDenied() {
        ToolContext context = ToolContext.create("doctor");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.PERMISSION_DENIED);
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void observesGuardrailBlocked() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", -1));

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.GUARDRAIL_BLOCKED);
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void observesApprovalRejected() {
        when(tool.requiresApproval()).thenReturn(true);
        when(toolApprovalHandler.decide(any())).thenReturn(ToolApprovalDecision.REJECTED);

        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.APPROVAL_REJECTED);
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void observesSuccess() {
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.SUCCESS);
        assertThat(observation.getToolName()).isEqualTo("generic_tool");
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(observation.getRequestId()).isEqualTo(context.getRequestId());
        assertThat(observation.getDuration()).isGreaterThanOrEqualTo(java.time.Duration.ZERO);
    }

    @Test
    void observesExecutionFailedWhenToolThrows() {
        when(tool.execute(any(), anyMap())).thenThrow(new RuntimeException("boom"));

        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolExecutionObservation observation = capturedObservation();
        assertThat(observation.getOutcome()).isEqualTo(ToolAuditOutcome.EXECUTION_FAILED);
        assertThat(observation.getExecutionId()).isEqualTo(context.getExecutionId());
    }

    @Test
    void doesNotFailExecutionWhenObserverThrows() {
        doThrow(new RuntimeException("observer boom")).when(toolExecutionObserver).onToolExecuted(any());
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    private ToolExecutionObservation capturedObservation() {
        ArgumentCaptor<ToolExecutionObservation> captor = ArgumentCaptor.forClass(ToolExecutionObservation.class);
        verify(toolExecutionObserver).onToolExecuted(captor.capture());
        return captor.getValue();
    }
}
