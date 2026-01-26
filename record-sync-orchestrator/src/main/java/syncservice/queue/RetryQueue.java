package syncservice.queue;

import syncservice.constants.Constants;
import syncservice.model.SyncEvent;

import java.util.*;
import java.util.logging.Logger;

// Priorty queue for retries, ordered by retry time.
// Uses expontential backoff + jitter.

public class RetryQueue {
    
    private static final Logger log = Logger.getLogger(RetryQueue.class.getName());
    
    private final PriorityQueue<RetryItem> pq = new PriorityQueue<>((a, b) -> Long.compare(a.retryAt, b.retryAt));
    private final Random rng = new Random();

    private static class RetryItem {
        long retryAt; 
        SyncEvent evt;
        
        RetryItem(long retryAt, SyncEvent evt) {
            this.retryAt = retryAt;
            this.evt = evt;
        }
    }

    public boolean schedule(SyncEvent event) {
        if (event.attempts >= Constants.MAX_RETRIES) {
            log.warning(event.id + " exceeded max retries (" + event.attempts + ")");
            return false; 
        }
        
        double delaySec = Math.min(Constants.BACKOFF_BASE_SEC * Math.pow(2, event.attempts), Constants.BACKOFF_MAX_SEC);
        
        delaySec += rng.nextDouble() * Constants.JITTER_MAX_SEC;
        long retryAt = System.currentTimeMillis() + (long)(delaySec * 1000);
        
         synchronized (pq) {
            pq.offer(new RetryItem(retryAt, event));
        }

        log.info("Retry scheduled for " + event.id + " in " + String.format("%.1f", delaySec) + "s (attempt " + (event.attempts + 1) + ")");
        return true;
    }

    public SyncEvent poll() {
        synchronized (pq) {
            RetryItem item = pq.peek();
            if (item != null && item.retryAt <= System.currentTimeMillis()) {
                pq.poll();
                item.evt.attempts++;
                return item.evt;
            }
        }

        return null;
    }

    public int size() {
        
        synchronized (pq) {
            return pq.size();
        }
    }
}

