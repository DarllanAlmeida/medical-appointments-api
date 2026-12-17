package medical_appointments_api.agent;

public interface Agent {

    AgentDecision decide(AgentRequest request, AgentContext context, ExecutionState executionState);
}
