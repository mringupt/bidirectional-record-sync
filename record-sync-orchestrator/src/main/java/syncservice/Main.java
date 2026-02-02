package syncservice;

import java.util.*;
import syncservice.constants.Constants;
import syncservice.model.SyncEvent;

public class Main {
    
    public static void main(String[] args) throws Exception {
        System.out.println("Bidirectional Record Sync Service");
        SyncService outboundSvc = new SyncService(Constants.NUM_WORKERS, Constants.RATE_LIMIT_PROBABILITY);
        ExternalSyncService inboundSvc = new ExternalSyncService(Constants.NUM_WORKERS, Constants.RATE_LIMIT_PROBABILITY);
        outboundSvc.start();
        inboundSvc.start();
        
        System.out.println("============================================================");
        System.out.println("OUTBOUND: Sending 2 events from System A to System B");
        outboundSvc.submit(new SyncEvent("rec-1", 1, Map.of("name", "John", "email", "john@a.com")));
        outboundSvc.submit(new SyncEvent("rec-2", 1, Map.of("name", "Jane", "email", "jane@a.com")));
        
        System.out.println("============================================================");
        System.out.println("INBOUND: Polling 2 events from System B to System A");
        System.out.println("============================================================");
        
        Thread.sleep(3000);
        
        while (!outboundSvc.idle() || !inboundSvc.idle()) {
            Thread.sleep(200);
        }
        Thread.sleep(500);
        
        
        outboundSvc.stop();
        inboundSvc.stop();
    }
}
