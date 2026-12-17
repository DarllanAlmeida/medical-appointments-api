package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolResult;

public final class ExecutionStep {

    private final int stepIndex;
    private final ToolCall toolCall;
    private final ToolResult toolResult;

    public ExecutionStep(int stepIndex, ToolCall toolCall, ToolResult toolResult) {
        this.stepIndex = stepIndex;
        this.toolCall = toolCall;
        this.toolResult = toolResult;
    }

    public int getStepIndex() {
        return stepIndex;
    }

    public ToolCall getToolCall() {
        return toolCall;
    }

    public ToolResult getToolResult() {
        return toolResult;
    }
}
