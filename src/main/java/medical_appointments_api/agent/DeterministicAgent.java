package medical_appointments_api.agent;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DeterministicAgent implements Agent {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+");

    @Override
    public AgentDecision decide(AgentRequest request, AgentContext context, ExecutionState executionState) {

        if (!executionState.getSteps().isEmpty()) {
            ExecutionStep lastStep = executionState.getSteps().get(executionState.getStepCount() - 1);
            return AgentDecision.finish(lastStep.getToolResult());
        }

        String message = request.getMessage() == null ? "" : request.getMessage().toLowerCase();

        boolean mentionsDoctors = message.contains("medic") || message.contains("médic") || message.contains("doctor");

        if (!mentionsDoctors) {
            throw new IllegalArgumentException(
                    "Unable to determine a Tool for request: " + request.getMessage());
        }

        Matcher matcher = NUMBER_PATTERN.matcher(message);

        if (matcher.find()) {
            long specialtyId = Long.parseLong(matcher.group());
            return AgentDecision.callTool(new ToolCall("search_doctors", Map.of("specialtyId", specialtyId)));
        }

        return AgentDecision.callTool(new ToolCall("search_doctors", Map.of()));
    }
}
