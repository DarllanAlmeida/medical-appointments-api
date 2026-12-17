package medical_appointments_api.harness;

/**
 * One key/value fact remembered for a single user. Represents current state, not a log: a
 * write with the same userId + key overwrites the previous MemoryEntry.
 */
public class MemoryEntry {

    private final String userId;
    private final String key;
    private final String value;

    public MemoryEntry(String userId, String key, String value) {
        this.userId = userId;
        this.key = key;
        this.value = value;
    }

    public String getUserId() {
        return userId;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }
}
