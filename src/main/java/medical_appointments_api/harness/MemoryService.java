package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Enforces Memory's contract invariants and translates them into MemoryEntry, delegating actual
 * storage to MemoryStore. Depends only on the MemoryStore interface, never on a concrete
 * implementation.
 */
@Component
public class MemoryService {

    private final MemoryStore memoryStore;

    public MemoryService(MemoryStore memoryStore) {
        this.memoryStore = memoryStore;
    }

    public List<MemoryEntry> read(String userId) {
        return memoryStore.read(userId);
    }

    public void write(String userId, String key, String value) {
        if (isBlank(userId) || isBlank(key) || isBlank(value)) {
            throw new IllegalArgumentException(
                    "Memory write requires a non-blank userId, key and value.");
        }
        memoryStore.write(new MemoryEntry(userId, key, value));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
