package syncservice.worker;

import syncservice.api.ExternalApiClient;
import syncservice.model.SyncEvent;
import syncservice.queue.MessageQueue;
import syncservice.ratelimit.RateLimiter;

import java.util.Map;
import java.util.logging.Logger;

public class ExternalSyncWorker implements Runnable {
    private static final Logger log = Logger.getLogger(ExternalSyncWorker.class.getName());
    
    private int id;
    private final RateLimiter rl;
    private ExternalApiClient apiClient;
    private MessageQueue messageQueue;
    private volatile boolean running = true;

    public ExternalSyncWorker(int id, RateLimiter rl, ExternalApiClient apiClient, MessageQueue messageQueue) {
        this.id = id;
        this.rl = rl;
        this.apiClient = apiClient;
        this.messageQueue = messageQueue;
    }
    
    @Override
    public void run() {
        log.info("External Sync Worker " + id + " started");

        while (running) {
            try {
                rl.acquire();
                Map<String, SyncEvent> result = apiClient.getUpdates();
                
                if (result != null && !result.isEmpty()) {
                    process(result);
                }
                
                Thread.sleep(200); 
                
            } catch (InterruptedException e) {
                break;
            } catch (Exception ex) {
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }
    }

    public void process(Map<String, SyncEvent> events) {
        for (Map.Entry<String, SyncEvent> entry : events.entrySet()) {
            SyncEvent event = entry.getValue();
            messageQueue.put(event);
            System.out.println("Received from System B: " + event.recordId + " v" + event.version);
        }
    }

    public void stop() {
        running = false;
    }
}
