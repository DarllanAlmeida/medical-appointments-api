package medical_appointments_api.agent;

import medical_appointments_api.harness.ToolContext;
import medical_appointments_api.harness.ToolRegistry;
import medical_appointments_api.harness.ToolResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Owns the agent execution loop: builds the AgentContext once, then repeatedly asks the Agent
 * for a decision and, when that decision calls a Tool, executes it through the ToolRegistry and
 * folds the result into the ExecutionState before asking the Agent again.
 * <p>
 * The Agent only proposes decisions (via {@link Agent#decide}); this class is the sole owner of
 * the loop itself, the step counter, the ExecutionState and the termination rules.
 */
@Component
public class AgentRuntime {

    private static final int DEFAULT_MAX_STEPS = 5;

    private final Agent agent;
    private final AgentContextManager agentContextManager;
    private final ToolRegistry toolRegistry;
    private final int maxSteps;
    private final AgentExecutionObserver agentExecutionObserver;

    public AgentRuntime(Agent agent, AgentContextManager agentContextManager, ToolRegistry toolRegistry) {
        this(agent, agentContextManager, toolRegistry, DEFAULT_MAX_STEPS);
    }

    /**
     * The constructor Spring actually wires: requires an {@link AgentExecutionObserver} bean so
     * that, in the running application, AgentRuntime and ToolRegistry receive the same shared
     * observer instance and their records can be correlated by executionId.
     */
    @Autowired
    public AgentRuntime(
            Agent agent,
            AgentContextManager agentContextManager,
            ToolRegistry toolRegistry,
            AgentExecutionObserver agentExecutionObserver) {
        this(agent, agentContextManager, toolRegistry, DEFAULT_MAX_STEPS, agentExecutionObserver);
    }

    public AgentRuntime(
            Agent agent, AgentContextManager agentContextManager, ToolRegistry toolRegistry, int maxSteps) {
        this(agent, agentContextManager, toolRegistry, maxSteps, new InMemoryAgentExecutionObserver());
    }

    public AgentRuntime(
            Agent agent,
            AgentContextManager agentContextManager,
            ToolRegistry toolRegistry,
            int maxSteps,
            AgentExecutionObserver agentExecutionObserver) {
        this.agent = agent;
        this.agentContextManager = agentContextManager;
        this.toolRegistry = toolRegistry;
        this.maxSteps = maxSteps;
        this.agentExecutionObserver = agentExecutionObserver;
    }

    public ToolResult handle(AgentRequest request) {

        Instant startedAt = Instant.now();
        String executionId = UUID.randomUUID().toString();

        AgentContext context = agentContextManager.buildContext(request);
        ExecutionState executionState = ExecutionState.empty();

        for (int step = 0; step < maxSteps; step++) {

            AgentDecision decision;
            try {
                decision = agent.decide(request, context, executionState);
            } catch (Exception e) {
                recordExecutionSafely(
                        executionId, request.getInvokedBy(), startedAt,
                        executionState.getStepCount(), AgentExecutionOutcome.AGENT_ERROR);
                return ToolResult.failure(e.getMessage());
            }

            if (decision.isFinished()) {
                ToolResult finalResult = decision.getFinalResult();
                AgentExecutionOutcome outcome =
                        finalResult.isSuccess() ? AgentExecutionOutcome.COMPLETED : AgentExecutionOutcome.FAILED;
                recordExecutionSafely(
                        executionId, request.getInvokedBy(), startedAt, executionState.getStepCount(), outcome);
                return finalResult;
            }

            ToolCall toolCall = decision.getToolCall();
            ToolContext toolContext = ToolContext.create(executionId, request.getInvokedBy());

            ToolResult result = toolRegistry.execute(toolCall.getToolName(), toolContext, toolCall.getArguments());

            executionState = executionState.appendStep(new ExecutionStep(step, toolCall, result));
        }

        recordExecutionSafely(
                executionId, request.getInvokedBy(), startedAt,
                executionState.getStepCount(), AgentExecutionOutcome.MAX_STEPS_REACHED);
        return ToolResult.failure("Max steps (" + maxSteps + ") exceeded without a final answer.");
    }

    private void recordExecutionSafely(
            String executionId,
            String invokedBy,
            Instant startedAt,
            int stepCount,
            AgentExecutionOutcome outcome) {
        try {
            agentExecutionObserver.onExecutionFinished(new AgentExecution(
                    executionId, invokedBy, startedAt, Instant.now(), outcome, stepCount
            ));
        } catch (Exception e) {
            // Observability must never affect the functional outcome of an Agent execution.
        }
    }
}
