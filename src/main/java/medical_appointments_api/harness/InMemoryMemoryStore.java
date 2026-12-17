package medical_appointments_api.harness;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory MemoryStore, keyed by userId then by key so a write with the same userId + key
 * naturally overwrites the previous entry and different users never share storage.
 * <p>
 * {@code @Component}: exactly one Spring-managed instance, shared by WriteMemoryTool and
 * AgentContextManager, so a write in one execution is visible to a later read.
 */
@Component
public class InMemoryMemoryStore implements MemoryStore {

    private final Map<String, Map<String, MemoryEntry>> entriesByUserId = new ConcurrentHashMap<>();

    @Override
    public List<MemoryEntry> read(String userId) {
        if (userId == null) {
            return List.of();
        }
        Map<String, MemoryEntry> userEntries = entriesByUserId.get(userId);
        return userEntries == null ? List.of() : List.copyOf(userEntries.values());
    }

    @Override
    public void write(MemoryEntry entry) {
        entriesByUserId
                .computeIfAbsent(entry.getUserId(), userId -> new ConcurrentHashMap<>())
                .put(entry.getKey(), entry);
    }
}
