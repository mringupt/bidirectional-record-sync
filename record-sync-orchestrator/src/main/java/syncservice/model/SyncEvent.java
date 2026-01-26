package syncservice.model;

import java.util.Map;
import java.util.UUID;

// Represetns a sync event from the internal system
public class SyncEvent {
    public final String id;  
    public final String recordId;  
    public final long version;  
    public final Map<String, Object> payload; 
    public int attempts = 0; 
    // public long createdAt;  

    public SyncEvent(String recordId, long version, Map<String, Object> payload) {
        this.id = UUID.randomUUID().toString();
        this.recordId = recordId;
        this.version = version;
        this.payload = payload;
    }


}
