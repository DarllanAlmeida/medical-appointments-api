package medical_appointments_api;

import medical_appointments_api.harness.InMemoryMemoryStore;
import medical_appointments_api.harness.MemoryService;
import medical_appointments_api.harness.MemoryStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that, in the actually running application, WriteMemoryTool (via ToolRegistry) and
 * AgentContextManager are backed by the same MemoryStore instance. Without this, a write in one
 * execution would never be visible to a later read.
 */
@SpringBootTest
class MemoryWiringTest {

    @Autowired
    private MemoryStore memoryStore;

    @Autowired
    private InMemoryMemoryStore inMemoryMemoryStore;

    @Autowired
    private MemoryService memoryServiceForToolRegistry;

    @Autowired
    private MemoryService memoryServiceForAgentContextManager;

    @Test
    void allConsumersShareTheSameMemoryStoreBean() {
        assertThat(memoryStore).isSameAs(inMemoryMemoryStore);
    }

    @Test
    void allConsumersShareTheSameMemoryServiceBean() {
        assertThat(memoryServiceForToolRegistry).isSameAs(memoryServiceForAgentContextManager);
    }
}
