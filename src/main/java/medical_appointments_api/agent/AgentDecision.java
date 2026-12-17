package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolResult;

/**
 * What the Agent wants to happen next: either call a Tool, or finish the execution
 * with a final result. The Agent never executes anything itself; it only expresses intent.
 */
public final class AgentDecision {

    private enum Type {
        CALL_TOOL,
        FINISH
    }

    private final Type type;
    private final ToolCall toolCall;
    private final ToolResult finalResult;

    private AgentDecision(Type type, ToolCall toolCall, ToolResult finalResult) {
        this.type = type;
        this.toolCall = toolCall;
        this.finalResult = finalResult;
    }

    public static AgentDecision callTool(ToolCall toolCall) {
        if (toolCall == null) {
            throw new IllegalArgumentException("toolCall must not be null");
        }
        return new AgentDecision(Type.CALL_TOOL, toolCall, null);
    }

    public static AgentDecision finish(ToolResult finalResult) {
        if (finalResult == null) {
            throw new IllegalArgumentException("finalResult must not be null");
        }
        return new AgentDecision(Type.FINISH, null, finalResult);
    }

    public boolean isFinished() {
        return type == Type.FINISH;
    }

    public ToolCall getToolCall() {
        if (type != Type.CALL_TOOL) {
            throw new IllegalStateException("This decision does not carry a ToolCall: " + type);
        }
        return toolCall;
    }

    public ToolResult getFinalResult() {
        if (type != Type.FINISH) {
            throw new IllegalStateException("This decision does not carry a final ToolResult: " + type);
        }
        return finalResult;
    }
}
