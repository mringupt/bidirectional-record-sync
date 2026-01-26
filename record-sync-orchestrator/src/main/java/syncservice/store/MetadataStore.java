package syncservice.store;

import java.util.*;
import java.util.logging.Logger;

/**
 * In-memory store for tracking proccessed events and record versions.
 * In prod this would be Redis or somthing similar.
 */
public class MetadataStore {
    private static final Logger log = Logger.getLogger(MetadataStore.class.getName());
    
    private final Map<String, Long> versions = new HashMap<>();
    private final Set<String> seen = new HashSet<>();
    public synchronized boolean tryProcess(String eventId) {
        boolean isNew = seen.add(eventId);
        if (!isNew) {
            log.info("Duplicate event " + eventId + " (already processed)");
        }
        return isNew;
    }

    public synchronized boolean shouldSync(String recordId, long ver) {
        Long lastVer = versions.get(recordId);
        if (lastVer != null && ver <= lastVer) {
            log.info("Stale event for " + recordId + " (v" + ver + " <= v" + lastVer + ")");
            return false;
        }
        return true;
    }

    public synchronized void updateVersion(String recordId, long ver) {
        Long current = versions.get(recordId);
        if (current == null || ver > current) {
            versions.put(recordId, ver);
        }
    }



    public synchronized int recordCount() {
        return versions.size();
    }

    public synchronized int processedCount() {
        return seen.size();
    }
}
