package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryToolAuditLoggerTest {

    private final InMemoryToolAuditLogger logger = new InMemoryToolAuditLogger();

    @Test
    void startsEmpty() {
        assertThat(logger.getEvents()).isEmpty();
    }

    @Test
    void logsASingleEvent() {
        ToolAuditEvent event = anEvent("search_doctors", ToolAuditOutcome.SUCCESS);

        logger.log(event);

        assertThat(logger.getEvents()).containsExactly(event);
    }

    @Test
    void logsMultipleEventsInOrder() {
        ToolAuditEvent first = anEvent("search_doctors", ToolAuditOutcome.SUCCESS);
        ToolAuditEvent second = anEvent("search_doctors", ToolAuditOutcome.PERMISSION_DENIED);

        logger.log(first);
        logger.log(second);

        assertThat(logger.getEvents()).containsExactly(first, second);
    }

    private ToolAuditEvent anEvent(String toolName, ToolAuditOutcome outcome) {
        return new ToolAuditEvent("exec-1", "req-1", toolName, "admin", Map.of(), outcome, Instant.now());
    }
}
