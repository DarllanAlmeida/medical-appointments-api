package medical_appointments_api.harness;

import java.util.List;

public interface MemoryStore {

    /**
     * All entries belonging to userId. Never null; empty when the user has no memory yet or
     * userId is null.
     */
    List<MemoryEntry> read(String userId);

    /**
     * Stores entry, overwriting any existing entry with the same userId + key.
     */
    void write(MemoryEntry entry);
}
