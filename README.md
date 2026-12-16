# my-pim:

[CI workflow](.github/workflows/ci.yml)

A personal Spring Boot + PostgreSQL (Docker) backend project inspired by Product Information Management (PIM) systems.

This project is intentionally designed as a technical showcase focusing on backend architecture, domain modeling, database design, export/batch processing, and integration testing — rather than a production-ready application.

Current primary functionality:
Supports scheduled and REST-triggered export jobs with chunk-based parallel asynchronous processing,
structured payload handling, XML generation, and S3 upload integration,
and Micrometer-based metrics for monitoring job duration, success/failure rates, and running jobs,
**and reliable asynchronous event delivery via the Outbox pattern, supporting both Webhook push and API-based pull modes.**

### Run the Articles page locally

Start Spring Boot on port 8081 with a local PostgreSQL database initialized by
Flyway. From the `frontend` directory, run `npm ci` and `npm start`, then open
`http://localhost:4200/articles`. The Angular development server proxies
`/api/**` to `http://localhost:8081`.

The page requests `GET /api/articles?client=12` by default, matching the seed
data. The required `client` parameter scopes the query. The endpoint returns
JSON rows ordered by ID with `id`, `articleNo`, `articleType`, `client`, and
`deleted` fields. The list includes soft-deleted rows so both summary counts
cover the full client list. Search, sorting, and pagination run in the browser.
The query parameter provides filtering only. Public access requires tenant
authorization.

### Run the Job Management Dashboard locally

Use the same Spring Boot and Angular development servers as the Articles page,
then open `http://localhost:4200/jobs`. The dashboard uses client `12`, which
the Flyway seed gives a job definition named `daily export`. History starts
empty in a fresh database and displays committed scheduler runs as they become
available. Use a development environment with existing history to inspect
artifact metadata.

| Endpoint | Query parameters | Response |
| --- | --- | --- |
| `GET /api/jobs` | Required `client` | Job definitions ordered by ID, including disabled jobs |
| `GET /api/jobs/history` | Required `client`. Optional `jobId`, `status`, `page`, `size`, `sortBy`, `direction` | `content`, `page`, `size`, and `totalElements` for the same query scope |

For example, request
`GET /api/jobs/history?client=12&status=FAILED&page=0&size=10&sortBy=scheduledTime&direction=DESC`.
History defaults to zero-based page `0`, size `10`, and descending scheduled
time. Size ranges from 1 to 100. Sort by `scheduledTime`, `startedAt`, or
`finishedAt` in `ASC` or `DESC` order. The run ID breaks time ties in the same
direction. PostgreSQL places missing timestamps last in ascending order and
first in descending order. Status values are `RUNNING`, `SUCCESS`, `FAILED`,
and `SKIPPED`.

An empty result returns HTTP 200 with an empty list or page. An unknown
`jobId` or one outside the requested client returns HTTP 404. Missing required
parameters and invalid paging, sort, or status values return HTTP 400. Each
history row includes the run ID and UUID, job ID, status, timestamps, elapsed
milliseconds when both timestamps exist, and optional artifact metadata.

Use the **Job Definitions** tab to inspect job names, cron expressions, and
next run times. In **Job History**, select a status, sort by a time column, and
use the paginator when enough runs match. **Matching Runs** reports the server
total for the selected status across all pages. **Refresh** reloads both views,
resets history to the first page, and preserves its filter and sort. The
dashboard uses the browser time zone for displayed dates. The scheduler
commits history when its transaction ends, which limits live
`RUNNING` visibility.

Both endpoints use the client parameter for query scoping. Treat the dashboard
as a local development feature until authenticated tenant authorization is in
place.

### 1. Project Positioning
* Senior Java Backend interview portfolio
* Backend architecture & data modeling showcase
* Inspired by enterprise-grade PIM  systems
* Not a CRUD demo
* Not a full-featured PIM product


### 2. Tech Stack:
* Java 21,
* Spring Boot 3, 
* Spring Web,
* Spring Data JPA,
* PostgreSQL 16 
  * Dockerized for local development
  * Provisioned via Testcontainers for integration tests
* Flyway 
  * database schema migrations 
  * test data seeding
* Testcontainers (integration testing with real PostgreSQL)
* Docker & Docker Compose,
* Gradle (build tool),
* Hibernate / JPA,
* Lombok
* AWS S3 SDK
* JUnit 5
* GitHub Actions (CI)
* Micrometer (metrics & observability,Timers, Counters, Running job gauges)
* OpenTelemetry (Java Agent) + OTEL Collector + Jaeger (distributed tracing via OTLP)
* Resilience4j(for S3 upload fault tolerance)
* Spring WebFlux WebClient (outbound webhook delivery)
* Outbox Pattern (reliable event publishing and delivery)
  * Supports push (Webhook) 
  * Supports pull (API) consumption modes
  * PostgreSQL-based claim/lease processing (`FOR UPDATE SKIP LOCKED`)

### 3. Project Structure
(full structure is in project-structure.txt)
```
src/main/java
 └── com/song/my_pim
     ├── common        # Shared utilities
     ├── config        # Configuration
     ├── dto           # Data transfer objects
     ├── entity        # JPA entities
     ├── repository   # Data access layer
     ├── service      # Business logic
     │   └── exportjob   # Export job, chunking, async, writers
     ├── specification# JPA Specifications
     └── web           # REST controllers
```
The structure follows a layered architecture, with additional sub-packages introduced where complexity justifies it (e.g. export jobs).


### 4. Domain Model Overview

Core Domains
* Article / Product
  * Multi-tenant (client)
  * Logical deletion
  * Multiple lifecycle status fields
* Attributes (EAV model)
  * Multiple value types (STRING, NUMBER, BOOLEAN, DATE, ENUM)
  * Multi-value support
* Pricing
  * Price definitions separated from article-price relations
  * Time-based validity
* Job / Scheduler
  * Job definitions and job history tracking
  * Repository support for scheduled execution records
* Category Tree (prepared)
  * Tree schema designed but business logic not yet implemented
* User / Role / Right (prepared)
  * Schema prepared for future security integration
* Integration / Delivery
  * Outbox-based event publishing (ExportCompleted events)
  * Configurable delivery targets (Webhook)
  * Lease-based claiming
  * Supports both push delivery (webhook) and pull consumption (API)


### 5. Database Design

The database schema reflects patterns commonly used in enterprise PIM systems, with a strong focus on auditability, consistency, and export-oriented read performance.

Key Characteristics
* Multi-tenant design  
  Most business tables include a client column for tenant isolation.
* Logical deletion  
  Records are soft-deleted using a deleted flag to preserve historical data.

* Centralized audit fields  
  All domain tables include:
  * creation_time
  * update_time
  * creation_user
  * update_user  
A shared PostgreSQL trigger automatically updates update_time on every update, ensuring consistency even for bulk SQL operations.

####  Modeling Highlights

* Article / Product  
Unified table with article_type differentiation and multiple status fields, reflecting common enterprise lifecycle management patterns.
* Category Tree (prepared)  
Designed using a combination of adjacency list and materialized path (parent_node, hierarchy_path, level_no), supporting multiple independent trees.
* Attributes (EAV)  
Entity–Attribute–Value model with multi-value support and ENUM lookups via a dedicated table.
* Pricing  
Clean separation between price definitions and article-price relations, supporting multiple price types and time validity.

#### Migration & Testing
* Database schema and seed data are fully managed via Flyway
* Integration tests use Testcontainers with a real PostgreSQL instance


### 6. **Export Architecture (Core Focus)**

Export functionality is the primary focus of this project and demonstrates progressive backend design.

#### Export Evolution :
(These are 3 export jobs)
* 1. Advanced async & chunk-based export 
  * Streaming XML via XMLStreamWriter
  * Chunk-based processing
  * Asynchronous writers
  * Temporary file merging
  * Payload abstraction for extensibility
  * Upload to AWS S3  (with Resilience4j to retry failed uploads)
  * scheduled job execution


* 2. Structured export with prices
  * Articles with attributes and prices
  * Improved XML structure
  * Clear separation of concerns
  * Upload to AWS S3


* 3. Simple paged export
  * Articles with attributes
  * No pricing
  * Page-based processing
  
#### Key Components :

* ExportJobContext – shared runtime context
* ExportJobPayloadHandler – pluggable output targets
* Chunk & async writers
* Streaming XML generation (low memory footprint)
* Job scheduling & execution tracking
* S3 bucket upload and export storage
* Fault Tolerance (Resilience4j for S3 upload)
  “A fault-injection switch is available for local testing to trigger retry behavior.”
* 
This architecture mirrors real-world batch/export systems handling large datasets.

#### Integration Delivery (Outbox + Webhook Push + Pull)
* Export jobs produce an artifact (XML) and persist execution results in job_history (run tracking + artifact metadata).
* On successful completion, an EXPORT_COMPLETED event is written to outbox_event (Outbox pattern).
* A scheduled Outbox publisher worker polls due events and delivers them to configured delivery_targets.
* In addition to push mode, a Pull API allows consumers to claim pending deliveries, acknowledge (ACK) or negatively acknowledge (NACK) them, enabling controlled, consumer-driven event processing.
* Payload includes job/run identifiers and the artifact URI (S3), enabling downstream systems to download the file (“pull”) after receiving the notification (“push”).


This mirrors enterprise integration platforms: pull (S3 download) + push (webhook) + event-driven reliability (outbox).

#### Observability & Metrics

Export execution is instrumented using Micrometer metrics:

* Timer (duration per phase: export / upload)
* Counter (success / failure tracking with exception tagging)
* Gauge (currently running jobs per client and job type)
* In addition, Resilience4j metrics are exported via Micrometer/Prometheus (retry counts, circuit breaker state, bulkhead concurrency), enabling visibility into fault-tolerance behavior during S3 upload.

Metrics are tagged by:
* phase (export / upload)
* job_type
* client
* result (success / fail)
* exception type

This enables production-style monitoring and operational visibility of export workloads.

#### Tracing (OpenTelemetry + Jaeger)

This project supports distributed tracing for local debugging using OpenTelemetry and Jaeger.

**Components**
- **my-pim-app** runs with the OpenTelemetry **Java Agent** (`-javaagent:/otel/opentelemetry-javaagent.jar`)
- **OpenTelemetry Collector** receives traces via **OTLP** (gRPC/HTTP) on **4317/4318**
- **Jaeger (all-in-one)** stores and visualizes traces (UI on **16686**)

**Trace pipeline**
`my-pim-app (OTel Agent) → OTLP (4317/4318) → otel-collector → Jaeger`

**Jaeger UI**
- http://localhost:16686

**Ports (Docker Compose)**
- OTEL Collector: `4317` (OTLP/gRPC), `4318` (OTLP/HTTP)
- Jaeger UI: `16686`
- Jaeger gRPC ingestion (from collector): `14250`

> Note: This setup is intended for local development only (no auth / no persistence by default).> 


In production, tracing should be configured via environment variables and proper security controls.

### 7. API Example – Export Articles (XML)
> Note: (This endpoint triggers an export job. The XML file is generated using a
streaming, chunk-based writer and uploaded to S3. The response returns
the final S3 location of the exported file.)
* Endpoint :  
  * POST /api/exports/articlesAsync.xml/s3
* Headers :
  * Accept: application/json
  * Content-Type: application/json
* Request Body :  
  {
  "client": 12,
  "requestedBy": "demo-user"
  }
* Response (JSON)  
  {
  "s3Uri": "s3://my-pim-exports/exports/articles/client-12/articles-2026-01-24T17:34:04.147871600.xml"
  }  
  * s3Uri – Location of the generated XML export in the S3 bucket


Webhook Payload Example (ExportCompleted):
```json
{
  "eventId": "...",
  "eventType": "EXPORT_COMPLETED",
  "occurredAt": "...",
  "job": {
    "jobId": 1,
    "runId": 2,
    "runUid": "...",
    "jobType": "EXPORT_ARTICLES_XML_TO_S3",
    "clientId": 12
  },
  "artifact": {
    "uri": "s3://.../articles-....xml",
    "format": "XML",
    "schemaVersion": "v1"
  },
  "result": {
    "s3Uri": "s3://..."
  }
}
```
### 8. Testing & CI

* Integration tests run against a real PostgreSQL instance using Testcontainers
* Database schema and test data are applied via Flyway
* GitHub Actions CI
  * Java 21 (Temurin)
  * Full build & test execution
  * Artifact upload

This ensures that test behavior closely matches production-like environments.


### 9. How to Run Locally
* Prerequisites: 
  * Java 21+
  * Docker, Docker Compose
* Start PostgreSQL (Docker): docker compose up -d
* Application Configuration: (Configuration files containing credentials are excluded from version control.) Create a local config file, then "cp src/main/resources/application-example.properties \
  src/main/resources/application.properties"
* Run the Application: "./gradlew bootRun", or directly from IntelliJ via the Spring Boot run configuration.
* Database Initialization: V1__create_tables.sql (core tables), v2__seed_base_data.sql (sample data)
* - “Optional: Start tracing stack (Jaeger + otel-collector)”
 
### 10. Current Status
* Core domain entities
* Export architecture (streaming, async, chunk-based)
* Micrometer-based job monitoring (duration, counters, running gauges)
* PostgreSQL (Docker)
* Flyway migrations
* Integration tests with Testcontainers
* CI pipeline
* Resilience4j-based fault tolerance for S3 upload (retry/circuit-breaker/time-limiter/bulkhead)
* Event delivery via Outbox pattern (push + pull)

 Work in progress:
*  Category tree business logic
* Import functionality
* Security / authentication
* Advanced query optimization


### 11. Author :

Ziqiang Song,
Java Developer








































