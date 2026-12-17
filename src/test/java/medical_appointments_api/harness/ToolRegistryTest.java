package medical_appointments_api.harness;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ToolRegistryTest {

    private Tool tool;
    private ToolApprovalHandler toolApprovalHandler;
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        tool = mock(Tool.class);
        when(tool.getName()).thenReturn("generic_tool");
        when(tool.getSchema()).thenReturn(new ToolSchema(
                "generic_tool",
                "A generic tool used only to test ToolRegistry's validation behavior.",
                List.of(new ToolArgumentSchema("requiredArg", "integer", true, 1L, null))
        ));

        toolApprovalHandler = mock(ToolApprovalHandler.class);

        toolRegistry = new ToolRegistry(List.of(tool), toolApprovalHandler);
    }

    @Test
    void executesToolWhenRequiredArgumentIsPresentAndValid() {
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenRequiredArgumentIsMissing() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create(),
                Map.of()
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("requiredArg");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenArgumentTypeIsInvalid() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create(),
                Map.of("requiredArg", "not-a-number")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("requiredArg");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void executesToolWhenActorIsAuthorizedAndArgumentsAreValid() {
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenActorIsNotAuthorizedEvenWithValidArguments() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("doctor"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Permission denied");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenArgumentsAreInvalidEvenForAnAuthorizedActor() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of()
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("requiredArg");
        assertThat(result.getErrorMessage()).doesNotContain("Permission denied");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void executesToolWhenValidationPermissionAndGuardrailAllPass() {
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 10)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenGuardrailFailsEvenAfterValidationAndPermissionPass() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", -1)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("violates allowed range");
        assertThat(result.getErrorMessage()).doesNotContain("Permission denied");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotReachGuardrailWhenValidationFailsFirst() {
        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", "abc")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("requiredArg");
        assertThat(result.getErrorMessage()).doesNotContain("violates allowed range");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void executesToolWithoutAskingApprovalWhenApprovalIsNotRequired() {
        when(tool.requiresApproval()).thenReturn(false);
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
        verifyNoInteractions(toolApprovalHandler);
    }

    @Test
    void executesToolWhenApprovalIsRequiredAndApproved() {
        when(tool.requiresApproval()).thenReturn(true);
        when(toolApprovalHandler.decide(any())).thenReturn(ToolApprovalDecision.APPROVED);
        when(tool.execute(any(), anyMap())).thenReturn(ToolResult.success("ok"));

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isTrue();
        verify(tool).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenApprovalIsRequiredAndRejected() {
        when(tool.requiresApproval()).thenReturn(true);
        when(toolApprovalHandler.decide(any())).thenReturn(ToolApprovalDecision.REJECTED);

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("rejected");

        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotAskApprovalWhenValidationFails() {
        when(tool.requiresApproval()).thenReturn(true);

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of()
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("requiredArg");

        verifyNoInteractions(toolApprovalHandler);
        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotAskApprovalWhenPermissionFails() {
        when(tool.requiresApproval()).thenReturn(true);

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("doctor"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Permission denied");

        verifyNoInteractions(toolApprovalHandler);
        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotAskApprovalWhenGuardrailFails() {
        when(tool.requiresApproval()).thenReturn(true);

        ToolResult result = toolRegistry.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", -1)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("violates allowed range");

        verifyNoInteractions(toolApprovalHandler);
        verify(tool, never()).execute(any(), anyMap());
    }

    @Test
    void doesNotExecuteToolWhenApprovalIsRequiredAndNoHandlerIsConfigured() {
        when(tool.requiresApproval()).thenReturn(true);

        ToolRegistry registryWithoutApprovalHandler = new ToolRegistry(
                List.of(tool),
                List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy()),
                Optional.empty()
        );

        ToolResult result = registryWithoutApprovalHandler.execute(
                "generic_tool",
                ToolContext.create("admin"),
                Map.of("requiredArg", 5)
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("rejected");

        verify(tool, never()).execute(any(), anyMap());
    }
}
