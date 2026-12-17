package medical_appointments_api.harness;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WriteMemoryToolTest {

    private MemoryService memoryService;
    private ToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        memoryService = new MemoryService(new InMemoryMemoryStore());
        toolRegistry = new ToolRegistry(
                List.of(new WriteMemoryTool(memoryService)),
                List.of(new WriteMemoryPermissionPolicy()),
                Optional.empty()
        );
    }

    @Test
    void registersWriteMemoryToolByName() {
        assertThat(toolRegistry.getTool("write_memory")).isPresent();
    }

    @Test
    void doesNotRequireApproval() {
        assertThat(new WriteMemoryTool(memoryService).requiresApproval()).isFalse();
    }

    @Test
    void writesToTheInvokingActorsOwnMemoryAndSucceeds() {
        ToolResult result = toolRegistry.execute(
                "write_memory",
                ToolContext.create("patient-1"),
                Map.of("key", "preferred_time", "value", "afternoon")
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(memoryService.read("patient-1"))
                .extracting(MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactly(tuple("preferred_time", "afternoon"));
    }

    @Test
    void isBlockedByPermissionWhenInvokedByIsNull() {
        ToolResult result = toolRegistry.execute(
                "write_memory",
                ToolContext.create(),
                Map.of("key", "preferred_time", "value", "afternoon")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Permission denied");
        assertThat(memoryService.read(null)).isEmpty();
    }

    @Test
    void failsValidationWhenKeyIsMissing() {
        ToolResult result = toolRegistry.execute(
                "write_memory",
                ToolContext.create("patient-1"),
                Map.of("value", "afternoon")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("key");
        assertThat(memoryService.read("patient-1")).isEmpty();
    }

    @Test
    void failsValidationWhenValueIsMissing() {
        ToolResult result = toolRegistry.execute(
                "write_memory",
                ToolContext.create("patient-1"),
                Map.of("key", "preferred_time")
        );

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("value");
        assertThat(memoryService.read("patient-1")).isEmpty();
    }

    @Test
    void doesNotShareMemoryBetweenDifferentActors() {
        toolRegistry.execute(
                "write_memory", ToolContext.create("patient-1"),
                Map.of("key", "preferred_time", "value", "afternoon"));
        toolRegistry.execute(
                "write_memory", ToolContext.create("patient-2"),
                Map.of("key", "preferred_time", "value", "morning"));

        assertThat(memoryService.read("patient-1")).extracting(MemoryEntry::getValue).containsExactly("afternoon");
        assertThat(memoryService.read("patient-2")).extracting(MemoryEntry::getValue).containsExactly("morning");
    }
}
