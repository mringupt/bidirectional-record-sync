package syncservice.constants;

// All constants for the sync service
// TODO: load these from a config file or env vars eventualy
public class Constants {
    
    // --- Rate Limiter ---
    public static final double INITIAL_RATE = 50;  
    public static final double MIN_RATE = 5;
    public static final double MAX_RATE = 200;
    public static final double RATE_INCREASE = 5;  
    public static final double RATE_DECREASE_FACTOR = 0.5;  

    // --- External API simulation ---
    public static final int MIN_LATENCY_MS = 50;
    public static final int MAX_LATENCY_MS = 150;
    public static final double ERROR_PROBABILITY = 0.02; 
    // public static final double TIMEOUT_PROBABILITY = 0.01;

    // --- Retry ---
    public static final int MAX_RETRIES = 5;  
    public static final int RETRY_POLL_INTERVAL_MS = 200;
    public static final double BACKOFF_BASE_SEC = 0.5;
    public static final double BACKOFF_MAX_SEC = 30.0;
    public static final double JITTER_MAX_SEC = 0.5;

    // --- Worker ---
    public static final int WORKER_POLL_TIMEOUT_MS = 500;
    public static final int RATE_LIMIT_WAIT_MS = 10;

    // --- Service ---
    public static final int NUM_WORKERS = 4;
    public static final int SHUTDOWN_TIMEOUT_SEC = 5;

    // --- Demo / Testing ---
    public static final int NUM_EVENTS = 100;
    public static final int NUM_UNIQUE_RECORDS = 40;
    public static final double RATE_LIMIT_PROBABILITY = 0.2; 
}

