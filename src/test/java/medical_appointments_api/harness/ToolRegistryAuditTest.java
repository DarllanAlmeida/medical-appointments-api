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

class ToolRegistryAuditTest {

    private Tool tool;
    private ToolApprovalHandler toolApprovalHandler;
    private ToolAuditLogger toolAuditLogger;
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        tool = mock(Tool.class);
        when(tool.getName()).thenReturn("generic_tool");
        when(tool.getSchema()).thenReturn(new ToolSchema(
                "generic_tool",
                "A generic tool used only to test ToolRegistry's audit behavior.",
                List.of(new ToolArgumentSchema("requiredArg", "integer", true, 1L, null))
        ));

        toolApprovalHandler = mock(ToolApprovalHandler.class);
        toolAuditLogger = mock(ToolAuditLogger.class);

        toolRegistry = new ToolRegistry(List.of(tool), toolApprovalHandler, toolAuditLogger);
    }

    @Test
    void logsToolNotFound() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("missing_tool", context, Map.of());

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.TOOL_NOT_FOUND);
        assertThat(event.getToolName()).isEqualTo("missing_tool");
        assertThat(event.getRequestId()).isEqualTo(context.getRequestId());
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(event.getInvokedBy()).isEqualTo("admin");
        assertThat(event.getTimestamp()).isEqualTo(context.getInvokedAt());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void logsValidationFailed() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of());

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.VALIDATION_FAILED);
        assertThat(event.getToolName()).isEqualTo("generic_tool");
        assertThat(event.getRequestId()).isEqualTo(context.getRequestId());
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void logsPermissionDenied() {
        ToolContext context = ToolContext.create("doctor");
        Map<String, Object> arguments = Map.of("requiredArg", 5);

        toolRegistry.execute("generic_tool", context, arguments);

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.PERMISSION_DENIED);
        assertThat(event.getInvokedBy()).isEqualTo("doctor");
        assertThat(event.getArguments()).isEqualTo(arguments);
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void logsGuardrailBlocked() {
        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", -1));

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.GUARDRAIL_BLOCKED);
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void logsApprovalRejected() {
        when(tool.requiresApproval()).thenReturn(true);
        when(toolApprovalHandler.decide(any())).thenReturn(ToolApprovalDecision.REJECTED);

        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.APPROVAL_REJECTED);
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void logsSuccess() {
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolContext context = ToolContext.create("admin");
        Map<String, Object> arguments = Map.of("requiredArg", 5);

        toolRegistry.execute("generic_tool", context, arguments);

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.SUCCESS);
        assertThat(event.getRequestId()).isEqualTo(context.getRequestId());
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());
        assertThat(event.getInvokedBy()).isEqualTo("admin");
        assertThat(event.getArguments()).isEqualTo(arguments);
        assertThat(event.getTimestamp()).isEqualTo(context.getInvokedAt());

        verify(tool).execute(any(), anyMap());
    }

    @Test
    void logsExecutionFailedWhenToolThrows() {
        when(tool.execute(any(), anyMap())).thenThrow(new RuntimeException("boom"));

        ToolContext context = ToolContext.create("admin");

        toolRegistry.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.EXECUTION_FAILED);
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());
    }

    @Test
    void logsApprovalRejectedWhenNoHandlerIsConfigured() {
        when(tool.requiresApproval()).thenReturn(true);

        ToolRegistry registryWithoutApprovalHandler = new ToolRegistry(
                List.of(tool),
                List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy()),
                Optional.empty(),
                toolAuditLogger
        );

        ToolContext context = ToolContext.create("admin");

        registryWithoutApprovalHandler.execute("generic_tool", context, Map.of("requiredArg", 5));

        ToolAuditEvent event = capturedEvent();
        assertThat(event.getOutcome()).isEqualTo(ToolAuditOutcome.APPROVAL_REJECTED);
        assertThat(event.getExecutionId()).isEqualTo(context.getExecutionId());

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotFailExecutionWhenAuditLoggerThrows() {
        doThrow(new RuntimeException("logger boom")).when(toolAuditLogger).log(any());
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    private ToolAuditEvent capturedEvent() {
        ArgumentCaptor<ToolAuditEvent> captor = ArgumentCaptor.forClass(ToolAuditEvent.class);
        verify(toolAuditLogger).log(captor.capture());
        return captor.getValue();
    }
}
