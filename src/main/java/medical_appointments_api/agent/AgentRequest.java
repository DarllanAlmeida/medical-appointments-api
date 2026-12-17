package medical_appointments_api.agent;

public class AgentRequest {

    private final String message;
    private final String invokedBy;

    public AgentRequest(String message, String invokedBy) {
        this.message = message;
        this.invokedBy = invokedBy;
    }

    public String getMessage() {
        return message;
    }

    public String getInvokedBy() {
        return invokedBy;
    }
}
