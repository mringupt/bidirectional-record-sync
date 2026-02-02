package syncservice;

import syncservice.api.ExternalApiClient;
import syncservice.constants.Constants;
import syncservice.dataOrchestrator.DataOrchestrator;
import syncservice.queue.MessageQueue;
import syncservice.ratelimit.RateLimiter;
import syncservice.worker.ExternalSyncWorker;

import java.util.*;
import java.util.logging.Logger;

public class ExternalSyncService {
    private static final Logger log = Logger.getLogger(ExternalSyncService.class.getName());
    
    private final MessageQueue queue;  
    private final RateLimiter rl;

    private final ExternalApiClient api;
    
    private final List<ExternalSyncWorker> pollers = new ArrayList<>();
    private final List<Thread> pollerThreads = new ArrayList<>();
    
    private final List<DataOrchestrator> orchestrators = new ArrayList<>();
    private final List<Thread> orchThreads = new ArrayList<>();
    
    private int nWorkers;

    public ExternalSyncService(int numWorkers, double rateLimitProb) {
        queue = new MessageQueue(numWorkers);
        rl = new RateLimiter();
        api = new ExternalApiClient(rateLimitProb);
        this.nWorkers = numWorkers;
    }

    public void start() {
        ExternalSyncWorker poller = new ExternalSyncWorker(0, rl, api, queue);
        pollers.add(poller);
        Thread pt = new Thread(poller, "ext-poller-0");
        pollerThreads.add(pt);
        pt.start();
        
        for (int i = 0; i < nWorkers; i++) {
            DataOrchestrator orch = new DataOrchestrator(i, i, queue);
            orchestrators.add(orch);
            Thread ot = new Thread(orch, "data-orch-" + i);
            orchThreads.add(ot);
            ot.start();
        }
    }

    public void stop() {
        
        pollers.forEach(ExternalSyncWorker::stop);
        for (Thread t : pollerThreads) {
            try { t.join(Constants.SHUTDOWN_TIMEOUT_SEC * 1000L); } 
            catch (InterruptedException ignored) {}
        }
        
        orchestrators.forEach(DataOrchestrator::stop);
        for (Thread t : orchThreads) {
            try { t.join(Constants.SHUTDOWN_TIMEOUT_SEC * 1000L); } 
            catch (InterruptedException ignored) {}
        }
        
    }

    public boolean idle() {
        return queue.size() == 0;
    }
    
    public int getProcessedCount() {
        return orchestrators.stream().mapToInt(o -> o.processed).sum();
    }
}
