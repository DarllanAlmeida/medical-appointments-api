package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ToolApprovalGateTest {

    @Test
    void returnsNotRequiredWhenToolDoesNotRequireApproval() {
        Tool tool = mock(Tool.class);
        when(tool.requiresApproval()).thenReturn(false);

        ToolApprovalHandler handler = mock(ToolApprovalHandler.class);
        ToolApprovalGate gate = new ToolApprovalGate(Optional.of(handler));

        ToolApprovalDecision decision = gate.evaluate(tool, someRequest());

        assertThat(decision).isEqualTo(ToolApprovalDecision.NOT_REQUIRED);
        verifyNoInteractions(handler);
    }

    @Test
    void returnsApprovedWhenHandlerApproves() {
        Tool tool = mock(Tool.class);
        when(tool.requiresApproval()).thenReturn(true);

        ToolApprovalHandler handler = mock(ToolApprovalHandler.class);
        when(handler.decide(any())).thenReturn(ToolApprovalDecision.APPROVED);

        ToolApprovalGate gate = new ToolApprovalGate(Optional.of(handler));

        ToolApprovalDecision decision = gate.evaluate(tool, someRequest());

        assertThat(decision).isEqualTo(ToolApprovalDecision.APPROVED);
    }

    @Test
    void returnsRejectedWhenHandlerRejects() {
        Tool tool = mock(Tool.class);
        when(tool.requiresApproval()).thenReturn(true);

        ToolApprovalHandler handler = mock(ToolApprovalHandler.class);
        when(handler.decide(any())).thenReturn(ToolApprovalDecision.REJECTED);

        ToolApprovalGate gate = new ToolApprovalGate(Optional.of(handler));

        ToolApprovalDecision decision = gate.evaluate(tool, someRequest());

        assertThat(decision).isEqualTo(ToolApprovalDecision.REJECTED);
    }

    @Test
    void returnsRejectedWhenApprovalIsRequiredButNoHandlerIsConfigured() {
        Tool tool = mock(Tool.class);
        when(tool.requiresApproval()).thenReturn(true);

        ToolApprovalGate gate = new ToolApprovalGate(Optional.empty());

        ToolApprovalDecision decision = gate.evaluate(tool, someRequest());

        assertThat(decision).isEqualTo(ToolApprovalDecision.REJECTED);
    }

    private ToolApprovalRequest someRequest() {
        return new ToolApprovalRequest("generic_tool", "req-1", "admin", Map.of());
    }
}
