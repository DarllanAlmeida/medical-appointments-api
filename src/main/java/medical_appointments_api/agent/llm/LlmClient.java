package medical_appointments_api.agent.llm;

import medical_appointments_api.agent.AgentDecision;
import medical_appointments_api.agent.ExecutionState;
import medical_appointments_api.agent.ToolDefinition;

import java.util.List;

public interface LlmClient {

    AgentDecision decide(String userMessage, List<ToolDefinition> availableTools, ExecutionState executionState);
}
