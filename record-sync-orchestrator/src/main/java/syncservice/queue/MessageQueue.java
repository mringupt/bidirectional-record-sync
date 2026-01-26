package syncservice.queue;

import syncservice.model.SyncEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Partittioned in-memory queue(Mocking for Kafka). Events are routed to partitons by recordId hash
 * to ensure ordering per record. Basicaly a poor mans Kafka.
 */
public class MessageQueue {
    private final List<Deque<SyncEvent>> parts;
    private final int numParts;

    public MessageQueue(int numPartitions) {
        this.numParts = numPartitions;

        parts = new ArrayList<>(numPartitions);
        for (int i = 0; i < numPartitions; i++) {
            parts.add(new ArrayDeque<>());
        }
    }

    public void put(SyncEvent evt) {
        int p = Math.abs(evt.recordId.hashCode()) % numParts;
        
        synchronized (parts.get(p)) {
           
            parts.get(p).offer(evt);
        }
    }

    public SyncEvent poll(int partition) {
        synchronized (parts.get(partition)) {
            return parts.get(partition).poll();
        }
    }

    public int size() {
        int total = 0;
        for (Deque<SyncEvent> q : parts) {
            synchronized (q) {
                     total += q.size();
            }
        }
        return total;
    }

    
}
