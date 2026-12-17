package medical_appointments_api.harness;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class ToolRegistry {

    private static final List<ToolPermissionPolicy> DEFAULT_PERMISSION_POLICIES = List.of(
            new AdminPermissionPolicy(),
            new SearchDoctorsPermissionPolicy()
    );

    /**
     * Fallback for constructors that don't care about observability. Deliberately not a second
     * in-memory store: {@link medical_appointments_api.agent.InMemoryAgentExecutionObserver} is
     * the one canonical in-memory implementation, shared with AgentRuntime via Spring wiring.
     */
    private static final ToolExecutionObserver NO_OP_TOOL_EXECUTION_OBSERVER = observation -> { };

    private final Map<String, Tool> toolsByName;
    private final ToolArgumentValidator toolArgumentValidator = new ToolArgumentValidator();
    private final ToolPermissionChecker toolPermissionChecker;
    private final ToolArgumentGuardrail toolArgumentGuardrail = new ToolArgumentGuardrail();
    private final ToolApprovalGate toolApprovalGate;
    private final ToolAuditLogger toolAuditLogger;
    private final ToolExecutionObserver toolExecutionObserver;

    public ToolRegistry(
            List<Tool> tools,
            List<ToolPermissionPolicy> toolPermissionPolicies,
            Optional<ToolApprovalHandler> toolApprovalHandler) {
        this(tools, toolPermissionPolicies, toolApprovalHandler, new InMemoryToolAuditLogger());
    }

    /**
     * The constructor Spring actually wires: requires a {@link ToolExecutionObserver} bean so
     * that, in the running application, ToolRegistry and AgentRuntime receive the same shared
     * observer instance and their records can be correlated by executionId. ToolRegistry only
     * ever depends on this harness-local interface, never on any agent-package implementation.
     */
    @Autowired
    public ToolRegistry(
            List<Tool> tools,
            List<ToolPermissionPolicy> toolPermissionPolicies,
            Optional<ToolApprovalHandler> toolApprovalHandler,
            ToolExecutionObserver toolExecutionObserver) {
        this(tools, toolPermissionPolicies, toolApprovalHandler, new InMemoryToolAuditLogger(), toolExecutionObserver);
    }

    public ToolRegistry(List<Tool> tools) {
        this(tools, DEFAULT_PERMISSION_POLICIES, Optional.empty(), new InMemoryToolAuditLogger());
    }

    public ToolRegistry(List<Tool> tools, ToolApprovalHandler toolApprovalHandler) {
        this(tools, DEFAULT_PERMISSION_POLICIES, Optional.of(toolApprovalHandler), new InMemoryToolAuditLogger());
    }

    public ToolRegistry(List<Tool> tools, ToolApprovalHandler toolApprovalHandler, ToolAuditLogger toolAuditLogger) {
        this(tools, DEFAULT_PERMISSION_POLICIES, Optional.of(toolApprovalHandler), toolAuditLogger);
    }

    public ToolRegistry(
            List<Tool> tools,
            List<ToolPermissionPolicy> toolPermissionPolicies,
            Optional<ToolApprovalHandler> toolApprovalHandler,
            ToolAuditLogger toolAuditLogger) {
        this(tools, toolPermissionPolicies, toolApprovalHandler, toolAuditLogger, NO_OP_TOOL_EXECUTION_OBSERVER);
    }

    public ToolRegistry(
            List<Tool> tools,
            List<ToolPermissionPolicy> toolPermissionPolicies,
            Optional<ToolApprovalHandler> toolApprovalHandler,
            ToolAuditLogger toolAuditLogger,
            ToolExecutionObserver toolExecutionObserver) {

        this.toolPermissionChecker = new ToolPermissionChecker(toolPermissionPolicies);
        this.toolApprovalGate = new ToolApprovalGate(toolApprovalHandler);
        this.toolAuditLogger = toolAuditLogger;
        this.toolExecutionObserver = toolExecutionObserver;
        this.toolsByName = tools.stream()
                .collect(Collectors.toMap(
                        Tool::getName,
                        tool -> tool,
                        (existing, duplicate) -> {
                            throw new IllegalStateException(
                                    "Duplicate tool name registered: " + existing.getName()
                            );
                        }
                ));
    }

    public Optional<Tool> getTool(String name) {
        return Optional.ofNullable(toolsByName.get(name));
    }

    public List<Tool> listTools() {
        return List.copyOf(toolsByName.values());
    }

    public ToolResult execute(String toolName, ToolContext context, Map<String, Object> arguments) {

        Instant startedAt = Instant.now();

        Optional<Tool> tool = getTool(toolName);

        if (tool.isEmpty()) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.TOOL_NOT_FOUND);
            observeSafely(toolName, context, ToolAuditOutcome.TOOL_NOT_FOUND, startedAt);
            return ToolResult.failure("Tool not found: " + toolName);
        }

        List<String> validationErrors = toolArgumentValidator.validate(tool.get().getSchema(), arguments);

        if (!validationErrors.isEmpty()) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.VALIDATION_FAILED);
            observeSafely(toolName, context, ToolAuditOutcome.VALIDATION_FAILED, startedAt);
            return ToolResult.failure(String.join(" ", validationErrors));
        }

        if (!toolPermissionChecker.isAllowed(tool.get(), context)) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.PERMISSION_DENIED);
            observeSafely(toolName, context, ToolAuditOutcome.PERMISSION_DENIED, startedAt);
            String actor = context.getInvokedBy() == null ? "unknown" : context.getInvokedBy();
            return ToolResult.failure(
                    "Permission denied to execute tool '" + toolName + "' for actor '" + actor + "'.");
        }

        List<String> guardrailViolations = toolArgumentGuardrail.check(tool.get().getSchema(), arguments);

        if (!guardrailViolations.isEmpty()) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.GUARDRAIL_BLOCKED);
            observeSafely(toolName, context, ToolAuditOutcome.GUARDRAIL_BLOCKED, startedAt);
            return ToolResult.failure(String.join(" ", guardrailViolations));
        }

        ToolApprovalRequest approvalRequest = ToolApprovalRequest.from(tool.get(), context, arguments);
        ToolApprovalDecision approvalDecision = toolApprovalGate.evaluate(tool.get(), approvalRequest);

        if (approvalDecision == ToolApprovalDecision.REJECTED) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.APPROVAL_REJECTED);
            observeSafely(toolName, context, ToolAuditOutcome.APPROVAL_REJECTED, startedAt);
            return ToolResult.failure("Execution of tool '" + toolName + "' was rejected: approval was not granted.");
        }

        try {
            ToolResult result = tool.get().execute(context, arguments);
            logSafely(toolName, context, arguments, ToolAuditOutcome.SUCCESS);
            observeSafely(toolName, context, ToolAuditOutcome.SUCCESS, startedAt);
            return result;
        } catch (Exception e) {
            logSafely(toolName, context, arguments, ToolAuditOutcome.EXECUTION_FAILED);
            observeSafely(toolName, context, ToolAuditOutcome.EXECUTION_FAILED, startedAt);
            return ToolResult.failure(e.getMessage());
        }
    }

    private void logSafely(String toolName, ToolContext context, Map<String, Object> arguments, ToolAuditOutcome outcome) {
        try {
            toolAuditLogger.log(new ToolAuditEvent(
                    context.getExecutionId(),
                    context.getRequestId(),
                    toolName,
                    context.getInvokedBy(),
                    arguments,
                    outcome,
                    context.getInvokedAt()
            ));
        } catch (Exception e) {
            // Auditing must never affect the functional outcome of a Tool execution.
        }
    }

    private void observeSafely(String toolName, ToolContext context, ToolAuditOutcome outcome, Instant startedAt) {
        try {
            toolExecutionObserver.onToolExecuted(new ToolExecutionObservation(
                    context.getExecutionId(),
                    context.getRequestId(),
                    toolName,
                    startedAt,
                    Instant.now(),
                    outcome
            ));
        } catch (Exception e) {
            // Observability must never affect the functional outcome of a Tool execution.
        }
    }
}
