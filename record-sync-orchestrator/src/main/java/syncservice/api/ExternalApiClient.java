package syncservice.api;

import syncservice.constants.Constants;
import syncservice.model.SyncEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Logger;

public class ExternalApiClient {
    private static final Logger log = Logger.getLogger(ExternalApiClient.class.getName());
    
    private final double rlProb; 
    private final Random rng = new Random();
    
    public int calls = 0;
    public int successes = 0;
    public int rateLimits = 0;
   
    public ExternalApiClient(double rateLimitProb) {
        this.rlProb = rateLimitProb;
    }

    public String sync(SyncEvent event) throws ApiException {
        calls++;
        
        int latency = Constants.MIN_LATENCY_MS + rng.nextInt(Constants.MAX_LATENCY_MS - Constants.MIN_LATENCY_MS);
        try {
            Thread.sleep(latency);
        } catch (InterruptedException e) {
            throw new ApiException(500, "interrupted");
        }

        if (rng.nextDouble() < rlProb) {
            rateLimits++;
            log.warning("External API rate limited request for event " + event.id);
            double retryAfterSec = 0.5 + rng.nextDouble(); // random retry-after header
            throw new ApiException(429, "Too many requests", retryAfterSec);
        }

        if (rng.nextDouble() < Constants.ERROR_PROBABILITY) {
            // int code = rng.nextBoolean() ? 500 : 503;
            throw new ApiException(500, "Internal server error");
        }

        if (rng.nextDouble() < Constants.ERROR_PROBABILITY) {
            int[] clientErrors = {400, 401, 403, 404};
            int code = clientErrors[rng.nextInt(clientErrors.length)];
            throw new ApiException(code, "Client error");
        }

        successes++;
        String extId = "ext_" + UUID.randomUUID().toString().substring(0, 8);
        System.out.println("Sent to System B: " + event.recordId + " v" + event.version + " -> " + extId);
        
        return extId;
    }

   private int pollCount = 0;
    
    public Map<String, SyncEvent> getUpdates() {
        Map<String, SyncEvent> updates = new HashMap<>();
        
        pollCount++;
        if (pollCount == 1) {
            updates.put("ext-rec-1", new SyncEvent("ext-rec-1", 1, Map.of("name", "ExternalUser1")));
            updates.put("ext-rec-2", new SyncEvent("ext-rec-2", 1, Map.of("name", "ExternalUser2")));
        }
        
        return updates;
    }

    public static class ApiException extends Exception {
        public final int statusCode;
        public final double retryAfter; 

        public ApiException(int statusCode, String msg) {
            this(statusCode, msg, -1);
        }

        public ApiException(int statusCode, String msg, double retryAfter) {
            super(msg);
            this.statusCode = statusCode;
            this.retryAfter = retryAfter;
        }

        public boolean isRateLimit() {
            return statusCode == 429;
        }
        }
}
