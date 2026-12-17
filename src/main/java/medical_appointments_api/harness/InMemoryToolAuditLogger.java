package medical_appointments_api.harness;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryToolAuditLogger implements ToolAuditLogger {

    private final List<ToolAuditEvent> events = new CopyOnWriteArrayList<>();

    @Override
    public void log(ToolAuditEvent event) {
        events.add(event);
    }

    public List<ToolAuditEvent> getEvents() {
        return List.copyOf(events);
    }
}
