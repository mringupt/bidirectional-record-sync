package syncservice.queue;

import syncservice.model.SyncEvent;

import java.util.*;
import java.util.logging.Logger;

// Dead letter queue for events that cant be proccessed (4xx, max retries, etc)
public class DeadLetterQueue {
    private static final Logger log = Logger.getLogger(DeadLetterQueue.class.getName());
    
    private final Deque<SyncEvent> q = new ArrayDeque<>();

    public synchronized void add(SyncEvent event, String reason) {
        q.add(event);
        log.warning("Event " + event.id + " sent to DLQ: " + reason);
    }

    public synchronized int size() {
        return q.size();
    }
}
