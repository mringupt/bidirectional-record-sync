package syncservice.worker;

import syncservice.api.ExternalApiClient;
import syncservice.api.ExternalApiClient.*;
import syncservice.constants.Constants;
import syncservice.model.SyncEvent;
import syncservice.queue.DeadLetterQueue;
import syncservice.queue.MessageQueue;
import syncservice.ratelimit.RateLimiter;
import syncservice.queue.RetryQueue;
import syncservice.store.MetadataStore;

import java.util.logging.Logger;

/**
 * Worker thread that proccesses sync events from the queue.
 * Each worker is assinged to a partition for ordering guarentees.
 */
public class SyncWorker implements Runnable {
    private static final Logger log = Logger.getLogger(SyncWorker.class.getName());
    
    private final int id;
    private final int partition;
    private final MessageQueue q;
    private final RetryQueue retryQ;
    private final ExternalApiClient apiClient;
    private final RateLimiter rl;
    private final DeadLetterQueue dlq;
    private final MetadataStore meta;
    private volatile boolean running = true;

    public int processed = 0;
    public int succeeded = 0;
    public int skipped = 0;

    public SyncWorker(int id, int partition, MessageQueue queue, RetryQueue retryQueue,
                      ExternalApiClient api, RateLimiter limiter, DeadLetterQueue dlq,
                      MetadataStore store) {
        this.id = id;
        this.partition = partition;
        this.q = queue;
        this.retryQ = retryQueue;
        this.apiClient = api;
        this.rl = limiter;
        this.dlq = dlq;
        this.meta = store;
    }

    @Override
    public void run() {
        log.info("Worker " + id + " started (partition " + partition + ")");
        // System.out.println(">>> worker " + id + " thread: " + Thread.currentThread().getName());

        while (running) {
            try {
                SyncEvent evt = retryQ.poll();
                
                if (evt == null) {
                        evt = q.poll(partition);
                }
                
                if (evt != null) {
                    // System.out.println("w" + id + " got event: " + evt.recordId);
                    process(evt);
                } else {
                    Thread.sleep(50); 
                }
            } catch (InterruptedException e) {
                break;
            }
        }

        log.info("Worker " + id + " stopped ");
    }

    private void process(SyncEvent evt) throws InterruptedException {
            if (!meta.tryProcess(evt.id)) {
            skipped++;
            return;
        }

        if (!meta.shouldSync(evt.recordId, evt.version)) {
            skipped++;
            // System.out.println("skipping stale: " + evt.recordId + " v" + evt.version);
            return;
        }

        rl.acquire(); 
        processed++;

        try {
            String extId =  apiClient.sync(evt);
            // System.out.println("synced " + evt.recordId + " -> " + extId);
            rl.onSuccess();
            meta.updateVersion(evt.recordId, evt.version);
            succeeded++;

        } catch (ApiException ex) {
            if (ex.isRateLimit()) {
                rl.onRateLimit();
                retryQ.schedule(evt);
            } else {
                 dlq.add(evt, ex.statusCode + " " + ex.getMessage());
            }

        }
    }

    public void stop() {
        running = false;
    }
}
