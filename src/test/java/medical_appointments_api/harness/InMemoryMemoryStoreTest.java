package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class InMemoryMemoryStoreTest {

    private final InMemoryMemoryStore store = new InMemoryMemoryStore();

    @Test
    void readReturnsEmptyListWhenUserHasNoMemory() {
        assertThat(store.read("patient-1")).isEmpty();
    }

    @Test
    void readReturnsEmptyListWhenUserIdIsNull() {
        assertThat(store.read(null)).isEmpty();
    }

    @Test
    void writeThenReadReturnsTheEntry() {
        store.write(new MemoryEntry("patient-1", "preferred_time", "afternoon"));

        assertThat(store.read("patient-1"))
                .extracting(MemoryEntry::getUserId, MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactly(tuple("patient-1", "preferred_time", "afternoon"));
    }

    @Test
    void writingTheSameUserIdAndKeyOverwritesThePreviousValue() {
        store.write(new MemoryEntry("patient-1", "preferred_time", "afternoon"));
        store.write(new MemoryEntry("patient-1", "preferred_time", "morning"));

        assertThat(store.read("patient-1"))
                .extracting(MemoryEntry::getValue)
                .containsExactly("morning");
    }

    @Test
    void writingUnderADifferentKeyAddsAnEntryInsteadOfOverwriting() {
        store.write(new MemoryEntry("patient-1", "preferred_time", "afternoon"));
        store.write(new MemoryEntry("patient-1", "preferred_specialty", "cardiology"));

        assertThat(store.read("patient-1"))
                .extracting(MemoryEntry::getKey, MemoryEntry::getValue)
                .containsExactlyInAnyOrder(
                        tuple("preferred_time", "afternoon"),
                        tuple("preferred_specialty", "cardiology")
                );
    }

    @Test
    void differentUsersDoNotShareMemory() {
        store.write(new MemoryEntry("patient-1", "preferred_time", "afternoon"));
        store.write(new MemoryEntry("patient-2", "preferred_time", "morning"));

        assertThat(store.read("patient-1")).extracting(MemoryEntry::getValue).containsExactly("afternoon");
        assertThat(store.read("patient-2")).extracting(MemoryEntry::getValue).containsExactly("morning");
    }
}
