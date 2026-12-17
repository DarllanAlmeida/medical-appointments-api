package medical_appointments_api.agent;

/**
 * How a complete {@code AgentRuntime.handle(...)} run ended. Deliberately does not distinguish a
 * failing Tool from any other kind of failed conclusion: which Tool call (if any) failed is
 * already fully recoverable by correlating {@link medical_appointments_api.harness.ToolExecutionObservation}
 * records under the same executionId, so repeating that detail here would be a lossy summary of
 * data that already exists one level down.
 */
public enum AgentExecutionOutcome {

    /** The Agent reached {@code AgentDecision.finish(...)} with a successful ToolResult. */
    COMPLETED,

    /** The Agent reached {@code AgentDecision.finish(...)} but the ToolResult was a failure. */
    FAILED,

    /** {@code Agent.decide(...)} itself threw before ever producing a decision. */
    AGENT_ERROR,

    /** The loop was exhausted (maxSteps) without the Agent ever finishing. */
    MAX_STEPS_REACHED
}
