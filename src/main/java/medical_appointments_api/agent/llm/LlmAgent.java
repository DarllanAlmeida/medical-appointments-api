package medical_appointments_api.agent.llm;

import medical_appointments_api.agent.Agent;
import medical_appointments_api.agent.AgentContext;
import medical_appointments_api.agent.AgentDecision;
import medical_appointments_api.agent.AgentRequest;
import medical_appointments_api.agent.ExecutionState;

public class LlmAgent implements Agent {

    private final LlmClient llmClient;

    public LlmAgent(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Override
    public AgentDecision decide(AgentRequest request, AgentContext context, ExecutionState executionState) {
        return llmClient.decide(request.getMessage(), context.getAvailableTools(), executionState);
    }
}
