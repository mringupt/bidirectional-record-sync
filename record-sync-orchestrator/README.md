# Record Sync Service

Syncs records from Internal System to external API.

## Proposed Architecture

![HLD](record_sync_service_hld.png)

## Language
    Java

## Prerequisites
    Java 11+ runtime required
    
## Run

```bash
./run.sh
```

## Components

- **MessageQueue** - Partitioned in memory queue (Kafka mock) (Key-RecordID)
- **SyncWorker** - Consumes events, calls external API(ECS Mock)
- **RateLimiter** - Global Token bucket + AIMD (halves rate on 429, increases on success)
- **RetryQueue** - Exponential backoff and jitter for failed requests
- **ExternalAPI** - Mock API that randomly returns 429,5xx & 4xx(CRM API Mock)
- **Dead Letter Queue**: Non-retryable errors (4xx, 5xx) sent to DLQ
- **MetaData Store**: Prevents stale updates using version tracking along with idempotency check (Mock Redis)

## Flow

1. Change events from Internal System are published to a partitioned queue (keyed by recordId)(CDC)

2. Workers consume events in order and perform idempotency + version checks

3. Workers acquire a global rate-limit token before calling the external API

4. On success (2xx) → rate increases additively (AIMD)

5. On 429 (rate limit) → rate drops by 50% and event is scheduled for retry

6. On 5xx / timeout → event is scheduled for retry with backoff + jitter

7. On 4xx (permanent error) → event is sent to the Dead Letter Queue

8. Retry queue processes eligible retries before new events

9.  Per-record ordering is preserved; retries never block other records

10. Processing stops after max retries or successful sync

## Tradeoffs

1. One way Sync-does not support full CRUD or bi-driectional sync
2. Redis based global rate limiting, more network calls
3. At least once processing-required idempotency and stale-update checks
4. Availabitly over Consistency, System is Eventually Consistent
