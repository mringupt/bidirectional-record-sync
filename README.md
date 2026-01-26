# bidirectional-record-sync

A bi-directional record synchronization service that can handle CRUD (Create, Read, Update, Delete) operations between two systems

### Problem Statement

Record-to-Record Synchronization Service
Design a bi-directional record synchronization service that can handle CRUD (Create, Read, Update,Delete) operations between two systems:
- System A (Internal): We have full access, including back-end services and storage.

-  System B (External): Accessible only via API. External APIs may have rate limits, and the data
models may differ from our internal system.

The system must handle over 300 million synchronization requests daily, with near real-time latency
and 99.9% availability.


### Functional Requirement

- The system must synchronize records between System A(Internal) and System B(External). Synchronization must be bi-directional  i.e changes in System A propagate to System B and vice versa. 
- System should support CRUD operations.
- System must provide conflict detection and resolution for concurrent updates.
- System must provide idempotent processing to safely handle retries.
- Schema Validation-Incoming and outgoing data must be validated against predefined schema
- Data Transformation & Mapping - System must transform data from System A schema to System B schema and vise versa
Support Multiple External CRM Provider
- Audit Logging - System must provide audit trail per record

### Non Functional Requirement

- System should handle 300Million + records sync operations per day.
- System should have high availability i.e 99.9 % uptime
- System must guarantee eventual consistency between systems.
-  System should have near real time syncronization.
- System should encrypt data at rest and in transit.
- System should be fault tolerant and resilient to partial failures
Data Compliance for PII.
- System should have end-to-end observability i.e metrics, logs and alerting

### Constraints

- System B is only accessible via CRUD APIs.
- External APIs cannot support unlimited requests as they are rate limited.
- External APIs availability and latency are unpredictable
- Each external System has their own CRUD APIs, schema,authentication and rate limits

### Assumptions

- Internal system can emit event for records level changes( CDC) with at least once delivery.
- System B doesn’t provide webhooks based APIs. Changes must be fetched via polling. The external system must provide polling with a filter on modified_date
- Even though each CRM has their rate limit documented, the system does not solely rely on static quotas, instead dynamically adapts based on runtime feedback
- Network calls to external systems are unreliable and must be retired with idempotency.
- Both systems have the Historic Data in Sync so for now we don't need to process the historic data in the system and is out of scope for this design.
- Authentication/Authorization between Internal and External Systems(CRMs) is already taken care of
- Updates for the same record are not guaranteed to be delivered in order to the external system. The external System must utilize the timestamp to discard the redundant updates


### Sub Problem this repo is solving 

[Internal-> External System Data Sync](record-sync-orchestrator/README.md)
Note: Right now we are mocking only a 1 external system for this exerise.

### Rough Back of the Envelope Estimation

- 300M Synchronization requests per day
- RPS=300,000,000/(24*60*60)=~3500 requests/second
- Peak RPS(assuming 3x Burst)= 3*QPS=~10,000 requests/second
- Bandwidth
Average Record Size-2KB
Daily Data Volume=300,000,000*2KB=~600GB/day =~7MB/s
- Peak Bandwidth=~20MB/s(Peak RPS)
- External API Sync Call- Each sync request ->1 external API update call
- Peak external write load= ~10k API requests/sec
Assuming External API Latency=200ms
Assuming one server can handle 1000 requests/sec, -minimum no of servers for average RPS=3-5 instances 
- for peak RPS,10-15 instances