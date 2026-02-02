package syncservice.dataOrchestrator;

import syncservice.model.SyncEvent;
import syncservice.queue.MessageQueue;

import java.util.logging.Logger;

public class DataOrchestrator implements Runnable {
    
    private final int id;
    private final int partition;
    private final MessageQueue queue; 

    private volatile boolean running = true;
    
    public int processed = 0;

    public DataOrchestrator(int id, int partition, MessageQueue queue) {
        this.id = id;
        this.partition = partition;
        this.queue = queue;
    }
    
    @Override
    public void run() {
        
        while (running) {
            try {
                SyncEvent event =   queue.poll(partition);
                
                if (event != null) {
                    processEvent(event);
                } else {
                    Thread.sleep(100);  
                }
            } catch (InterruptedException e) {
                break;
            }
        }
        


        
    }
    
    private void processEvent(SyncEvent event) {
        System.out.println("DB INSERT: " + event.recordId + " v" + event.version + " -> " + event.payload);
    }
    
    public void stop() {
        running = false;
    }
}

