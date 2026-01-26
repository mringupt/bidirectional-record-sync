package syncservice;

import syncservice.api.ExternalApiClient;
import syncservice.constants.Constants;
import syncservice.model.SyncEvent;
import syncservice.queue.DeadLetterQueue;
import syncservice.queue.MessageQueue;
import syncservice.queue.RetryQueue;
import syncservice.ratelimit.RateLimiter;
import syncservice.store.MetadataStore;
import syncservice.worker.SyncWorker;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/*
 * Main orchestrator for the sync pipline.
 * Wires up all componenets and manages worker lifecycle
 * 
 */
public class SyncService {
    private static final Logger log = Logger.getLogger(SyncService.class.getName());
    
    private final MessageQueue queue;
    private final RetryQueue retryQ;
    private final RateLimiter limiter;
    private final ExternalApiClient api;
    private final DeadLetterQueue dlq;
    private final MetadataStore store;
    private final List<SyncWorker> workers = new ArrayList<>();
    private final List<Thread> threads = new ArrayList<>();
    private int nWorkers;

    public SyncService(int numWorkers, double rateLimitProb) {
        queue = new MessageQueue(numWorkers);
        retryQ = new RetryQueue();
        limiter = new RateLimiter();
        api = new ExternalApiClient(rateLimitProb);
        dlq = new DeadLetterQueue();
        store = new MetadataStore();
        this.nWorkers = numWorkers;
        // System.out.println("SyncService init done");
    }

    public void start() {
        log.info("Starting with " + nWorkers + " workers");
        
        for (int i = 0; i < nWorkers; i++) {
            SyncWorker w = new SyncWorker(i, i, queue, retryQ, api, limiter, dlq, store);
            workers.add(w);
            Thread t = new Thread(w, "worker-" + i);
            threads.add(t);
            t.start();
        }
    }

    public void submit(SyncEvent event) {
        queue.put(event);
    }

    public void stop() {
        log.info("Stopping...");
        workers.forEach(SyncWorker::stop);
        for (Thread t : threads) {
            try { 
                t.join(Constants.SHUTDOWN_TIMEOUT_SEC * 1000L); 
            } catch (InterruptedException ignored) {}
        }
        log.info("Stopped");
    }

    public void printStats() {
        int processed = workers.stream().mapToInt(w -> w.processed).sum();
        int succeeded = workers.stream().mapToInt(w -> w.succeeded).sum();
        int skipped = workers.stream().mapToInt(w -> w.skipped).sum();
        // int failed = processed - succeeded - skipped; // TODO: fix later
        
        System.out.println("============================================================");
        System.out.println("Final Statistics");
        System.out.println("============================================================");
        System.out.println("Total Processed: " + processed);
        System.out.println("Successful:      " + succeeded);
        System.out.println("Rate Limited:    " + api.rateLimits);
        System.out.println("Skipped (stale/dup): " + skipped);
        System.out.println("Dead Letter Queue: " + dlq.size());
        System.out.println("Unique Records:    " + store.recordCount());
        System.out.println("============================================================");
    }

    public boolean idle() {
        return queue.size() == 0 && retryQ.size() == 0;
    }
}
