package medical_appointments_api.agent.llm;

import medical_appointments_api.agent.AgentDecision;
import medical_appointments_api.agent.ExecutionState;
import medical_appointments_api.agent.ExecutionStep;
import medical_appointments_api.agent.ToolCall;
import medical_appointments_api.agent.ToolDefinition;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FakeLlmClient implements LlmClient {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d+");

    @Override
    public AgentDecision decide(String userMessage, List<ToolDefinition> availableTools, ExecutionState executionState) {

        if (!executionState.getSteps().isEmpty()) {
            ExecutionStep lastStep = executionState.getSteps().get(executionState.getStepCount() - 1);
            return AgentDecision.finish(lastStep.getToolResult());
        }

        String message = userMessage == null ? "" : userMessage.toLowerCase();
        boolean mentionsDoctors = message.contains("medic") || message.contains("médic") || message.contains("doctor");

        boolean searchDoctorsIsAvailable = availableTools.stream()
                .anyMatch(definition -> "search_doctors".equals(definition.getName()));

        if (!mentionsDoctors || !searchDoctorsIsAvailable) {
            throw new IllegalArgumentException("Unable to propose a ToolCall for request: " + userMessage);
        }

        Matcher matcher = NUMBER_PATTERN.matcher(message);

        if (matcher.find()) {
            long specialtyId = Long.parseLong(matcher.group());
            return AgentDecision.callTool(new ToolCall("search_doctors", Map.of("specialtyId", specialtyId)));
        }

        return AgentDecision.callTool(new ToolCall("search_doctors", Map.of()));
    }
}
