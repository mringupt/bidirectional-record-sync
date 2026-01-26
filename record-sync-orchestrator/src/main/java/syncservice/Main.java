package syncservice;
import java.util.*;
import syncservice.constants.Constants;
import syncservice.model.SyncEvent;



public class Main {
    
    public static void main(String[] args) throws Exception {
        System.out.println("============================================================");
        System.out.println("Record Synchronization Orchestrator Service");
        System.out.println("============================================================");
        System.out.println("Configuration:");
        System.out.println("  - Workers: " + Constants.NUM_WORKERS);
        System.out.println("  - Test events: " + Constants.NUM_EVENTS);
        System.out.println("  -  API rate limit probability: " + (int)(Constants.RATE_LIMIT_PROBABILITY * 100) + "%");
        System.out.println("============================================================");

        SyncService svc = new SyncService(Constants.NUM_WORKERS, Constants.RATE_LIMIT_PROBABILITY);
        svc.start();

        Random rand = new Random();

        System.out.println("Submitting " + Constants.NUM_EVENTS + " events...");
        int duplicates = 0, stale = 0;
        for (int i = 0; i < Constants.NUM_EVENTS; i++) {
            Map<String, Object> data = new HashMap<>();
            data.put("value", i);
            
            String recordId = "rec-" + (i % Constants.NUM_UNIQUE_RECORDS);
            long version = i / Constants.NUM_UNIQUE_RECORDS + 1;
            
            SyncEvent event = new SyncEvent(recordId, version, data);
            svc.submit(event);

            if (rand.nextDouble() < 0.1) {
                svc.submit(event);
                duplicates++;
            }

            if (rand.nextDouble() < 0.1 && version > 1) {
                svc.submit(new SyncEvent(recordId, version - 1, data));
                stale++;
            }
        }
        int total = Constants.NUM_EVENTS + duplicates + stale;
       
        System.out.println("============================================================");
        System.out.println("Published " + total + " events (base: " + Constants.NUM_EVENTS + ", duplicates: " + duplicates + ", stale: " + stale + ")");
        System.out.println("============================================================");
        
        
        Thread.sleep(1000);
        while (!svc.idle()) {
            Thread.sleep(200);
        }
        Thread.sleep(500);

        svc.printStats();
        svc.stop();
    }
}
