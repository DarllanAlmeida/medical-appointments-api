package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class MemoryServiceTest {

    private final MemoryService memoryService = new MemoryService(new InMemoryMemoryStore());

    @Test
    void readReturnsEmptyListWhenUserHasNoMemory() {
        assertThat(memoryService.read("patient-1")).isEmpty();
    }

    @Test
    void readReturnsEmptyListWhenUserIdIsNull() {
        assertThat(memoryService.read(null)).isEmpty();
    }

    @Test
    void writeThenReadReturnsTheValue() {
        memoryService.write("patient-1", "preferred_time", "afternoon");

        assertThat(memoryService.read("patient-1"))
                .extracting(MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactly(tuple("preferred_time", "afternoon"));
    }

    @Test
    void writingTheSameKeyOverwritesThePreviousValue() {
        memoryService.write("patient-1", "preferred_time", "afternoon");
        memoryService.write("patient-1", "preferred_time", "morning");

        assertThat(memoryService.read("patient-1"))
                .extracting(MemoryEntry::getValue)
                .containsExactly("morning");
    }

    @Test
    void rejectsWriteWhenUserIdIsNull() {
        assertThatThrownBy(() -> memoryService.write(null, "preferred_time", "afternoon"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenKeyIsNull() {
        assertThatThrownBy(() -> memoryService.write("patient-1", null, "afternoon"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenKeyIsEmpty() {
        assertThatThrownBy(() -> memoryService.write("patient-1", "", "afternoon"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenKeyIsBlank() {
        assertThatThrownBy(() -> memoryService.write("patient-1", "   ", "afternoon"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenValueIsNull() {
        assertThatThrownBy(() -> memoryService.write("patient-1", "preferred_time", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenValueIsEmpty() {
        assertThatThrownBy(() -> memoryService.write("patient-1", "preferred_time", ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWriteWhenValueIsBlank() {
        assertThatThrownBy(() -> memoryService.write("patient-1", "preferred_time", "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void differentUsersDoNotShareMemory() {
        memoryService.write("patient-1", "preferred_time", "afternoon");
        memoryService.write("patient-2", "preferred_time", "morning");

        assertThat(memoryService.read("patient-1")).extracting(MemoryEntry::getValue).containsExactly("afternoon");
        assertThat(memoryService.read("patient-2")).extracting(MemoryEntry::getValue).containsExactly("morning");
    }
}
