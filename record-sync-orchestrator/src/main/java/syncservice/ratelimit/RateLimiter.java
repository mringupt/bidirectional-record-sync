package syncservice.ratelimit;

import syncservice.constants.Constants;

import java.util.logging.Logger;

/**
 * Token bucket rate limiter with AIMD (additive increase, multiplcative decrease).
 * Adapts to 429 respones from the external API.
 * 
 */
public class RateLimiter {
    private static final Logger log = Logger.getLogger(RateLimiter.class.getName());
    private double rate; 
    private final double minR;
    private final double maxR;
    private double tokens;
    private long lastTs; 

    public RateLimiter(double rate, double minRate, double maxRate) {
        this.rate = rate;
        this.minR = minRate;
        this.maxR = maxRate;
        this.tokens = rate; 
        this.lastTs = System.nanoTime();
    }

    public RateLimiter() {
        this(Constants.INITIAL_RATE, Constants.MIN_RATE, Constants.MAX_RATE);
    }

    public synchronized boolean tryAcquire() {
        refill();
        
        if (tokens >= 1) {
            
            tokens--;
            return true;
        }

        return false;
    }

    public void acquire() throws InterruptedException {
        while (!tryAcquire()) {
             Thread.sleep(Constants.RATE_LIMIT_WAIT_MS);
        }
    }

    private void refill() {
        long now = System.nanoTime();
        double elapsedSec = (now -  lastTs) / 1e9;
        tokens = Math.min(rate, tokens + elapsedSec * rate); 
        lastTs = now;
    }

    public synchronized void onSuccess() {
        double oldRate = rate;
        rate = Math.min(rate + Constants.RATE_INCREASE, maxR);
        // System.out.println("rate: " + oldRate + " -> " + rate);
        log.info("Rate increased to " + String.format("%.1f", rate) + "/sec");
    }

    public synchronized void onRateLimit() {
        rate = Math.max(rate * Constants.RATE_DECREASE_FACTOR, minR);
        tokens = Math.min(tokens, rate); 
        log.warning("Rate deecreased to " + String.format("%.1f", rate) + "/sec (AIMD)");
    }

    public double getRate() {
        return rate;
    }
}
