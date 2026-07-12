# Courier Tracker

Courier Tracker is a Spring Boot application built for courier tracking case. It receives courier location updates, persists courier movement, detects when couriers enter a 100 meter radius around stores, suppresses repeated same-store entrances within 1 minute, and exposes travelled distance calculations.

The normal business flow is location-driven: store entrances are derived from real courier location updates. The application does not create fake courier location records when a store entrance event is processed.

## Case Requirements

| Case Requirement | Implementation |
| --- | --- |
| Receive streaming courier geolocations | `POST /api/courier` publishes `LocationUpdateEvent` messages to Kafka. |
| Persist courier locations | `LocationEventConsumer` records consumed location updates in `courier_locations`. |
| Detect entrance within 100 meters of stores | `StoreService` checks loaded stores with the active distance strategy. |
| Suppress same-store re-entry within 1 minute | `StoreEntranceService` checks the latest courier/store entrance before saving a new one. |
| Query total courier travel distance | `GET /api/courier/total-distance/{courierId}` calculates distance from persisted locations. |
| Use at least two design patterns | Strategy pattern for distance calculation, observer/listener pattern for entrance event handling. |
| Provide easy run and test instructions | README plus detailed testing/manual/Kafka/cache docs. |

## Main Flow

```text
POST /api/courier
  -> LocationUpdateEvent
  -> Kafka topic: courier-locations
  -> LocationEventConsumer
  -> save CourierLocation
  -> find nearby stores
  -> save StoreEntrance when within radius and re-entry rule allows
```

Distance query flow:

```text
GET /api/courier/total-distance/{courierId}
  -> load courier locations ordered by timestamp
  -> sum segment distances with active DistanceCalculationStrategy
  -> return raw meter value
```

Auxiliary store entrance flow:

```text
POST /api/courier/store-entrance
  -> StoreEntranceEvent
  -> Kafka topic: store-entrance-events
  -> StoreEntranceEventConsumer
  -> StoreEntranceEventListener implementations
```

That auxiliary endpoint is useful for event injection/testing, but the primary case behavior detects entrances from location updates.

## Technology Stack

- Java 21
- Spring Boot 3.4.5
- Spring Web
- Spring Data JPA
- Spring Kafka
- Spring Cache with Caffeine
- Redis dependency and local container, available for future distributed cache usage
- Flyway
- H2 in-memory database
- Springdoc OpenAPI / Swagger UI
- Logback
- Lombok
- Gradle
- JUnit 5, Mockito, Instancio

## Design Highlights

### Location-driven Entrance Detection

Courier location records are the source of truth. Store entrances are derived business records created after proximity checks. This keeps total distance calculations clean because manual store entrance events do not insert artificial GPS points.

### Strategy Pattern

Distance calculation is pluggable through `DistanceCalculationStrategy`.

Current strategies:

- `haversineStrategy`
- `vincentyStrategy`

The active strategy can be changed through:

```http
POST /api/distance-calculation/strategy/{name}
```

### Observer / Listener Pattern

Store entrance events are dispatched to `StoreEntranceEventListener` implementations. This keeps persistence and future side effects, such as notifications, separate.

Current listeners:

- `StoreEntrancePersistenceListener`
- `StoreEntranceNotificationListener`

### Kafka-backed Processing

HTTP write endpoints publish Kafka events and return `202 Accepted`. The actual processing happens asynchronously in consumers.

Kafka setup includes:

- explicit topic beans
- courier ID as Kafka message key
- producer idempotence and `acks=all`
- configurable partitions, replication factor, and listener concurrency
- DLQ topics and exact source-topic routing

### Caffeine Store Cache

The store list is cached with Caffeine through Spring Cache.

Current cache:

| Cache | Data | Provider |
| --- | --- | --- |
| `stores` | list of stores from database | Caffeine |

Redis is configured and available locally, but it is not the active Spring Cache provider today.

## Project Structure

```text
courier-tracker/
├── src/main/java/com/sakaci/couriertracking/
│   ├── config/                  # App, Kafka, cache, OpenAPI, startup, store loading config
│   ├── controller/              # REST APIs
│   ├── domain/                  # DTOs, entities, repositories, constants
│   ├── event/                   # Kafka events, producers, consumers, listeners
│   ├── service/                 # Business services
│   └── strategy/                # Distance calculation strategies
├── src/main/resources/
│   ├── application.yml
│   ├── logback-spring.xml
│   ├── stores.json
│   ├── db/migration/
│   └── mock_coordinates/
├── src/test/java/               # Unit and integration-style tests
├── docker-compose.yml
├── Dockerfile
├── build.gradle
└── README.md
```

## Prerequisites

- Java 21
- Docker
- Gradle wrapper, included in the repository

Important local note:

The project targets Java 21. If your machine defaults to a newer JDK, run Gradle with `JAVA_HOME` pointed to Java 21.

Example:

```sh
JAVA_HOME=/Library/Java/JavaVirtualMachines/corretto-21.0.7/Contents/Home ./gradlew test
```

## Running Locally

Start infrastructure:

```sh
docker compose up -d
```

This starts:

- Kafka
- Zookeeper
- Redis

Run the app:

```sh
./gradlew bootRun
```

The app starts on:

```text
http://localhost:8080
```

Health check:

```sh
curl http://localhost:8080/actuator/health
```

Expected:

```json
{
  "status": "UP"
}
```

## Quick Case Demo

Send a courier location at a store:

```sh
curl -i -X POST http://localhost:8080/api/courier \
  -H "Content-Type: application/json" \
  -d '{
    "courierId": "courier-1",
    "lat": 40.9923307,
    "lng": 29.1244229
  }'
```

Expected response:

```http
202 Accepted
```

Send another nearby location:

```sh
curl -i -X POST http://localhost:8080/api/courier \
  -H "Content-Type: application/json" \
  -d '{
    "courierId": "courier-1",
    "lat": 40.9930000,
    "lng": 29.1244229
  }'
```

Query total distance:

```sh
curl http://localhost:8080/api/courier/total-distance/courier-1
```

Example response:

```json
74.443
```

The response is a raw numeric meter value.

## API Documentation

OpenAPI documentation is generated with Springdoc.

After starting the application:

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Swagger UI includes request examples, validation metadata, endpoint descriptions, and response codes.

## API Summary

### Courier APIs

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/courier` | Accept courier location update and publish Kafka event |
| `GET` | `/api/courier/total-distance/{courierId}` | Return total travelled distance in meters |
| `GET` | `/api/courier/last-distance/{courierId}` | Return latest segment distance in meters |
| `POST` | `/api/courier/store-entrance` | Publish auxiliary store entrance event |
| `POST` | `/api/courier/evict-cache` | Clear active Spring caches |

Location request:

```json
{
  "courierId": "courier-1",
  "lat": 40.9923307,
  "lng": 29.1244229
}
```

Store entrance event request:

```json
{
  "courierId": "courier-1",
  "storeId": "123e4567-e89b-12d3-a456-426614174000"
}
```

Validation:

- latitude must be between `-90` and `90`
- longitude must be between `-180` and `180`
- courier ID cannot be blank
- store ID cannot be null for store entrance events

### Distance Strategy APIs

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/distance-calculation/strategies` | List registered distance strategies |
| `POST` | `/api/distance-calculation/strategy/{name}` | Set active strategy |

Example:

```sh
curl -X POST http://localhost:8080/api/distance-calculation/strategy/vincentyStrategy
```

## Configuration

Main properties live in `src/main/resources/application.yml`.

| Property | Default | Description |
| --- | --- | --- |
| `server.port` | `8080` | HTTP server port |
| `spring.datasource.url` | `jdbc:h2:mem:courierdb;DB_CLOSE_DELAY=-1` | H2 database URL |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Validate schema against Flyway migrations |
| `spring.kafka.bootstrap-servers` | `localhost:29092` | Kafka bootstrap server |
| `spring.kafka.consumer.group-id` | `courier-group` | Kafka consumer group |
| `spring.cache.type` | `caffeine` | Declared cache type |
| `app.store-data-file` | `classpath:stores.json` | Store coordinate source |
| `app.proximity-threshold-meters` | `100` | Store entrance detection radius |
| `app.reentry-minutes-threshold` | `1` | Same courier/same store suppression window |
| `app.kafka.topics.location-updates` | `courier-locations` | Location update topic |
| `app.kafka.topics.store-entrances` | `store-entrance-events` | Store entrance event topic |
| `app.kafka.partitions` | `3` | Topic partitions for app-created topics |
| `app.kafka.replication-factor` | `1` | Topic replication factor for local single-broker setup |
| `app.kafka.listener-concurrency` | `3` | Kafka listener concurrency |

## Database

Flyway creates:

- `stores`
- `courier_locations`
- `store_entrances`

Indexes support:

- courier location lookup by courier ID
- ordered location reads by `(courier_id, timestamp)`
- entrance lookup by courier and store
- latest entrance checks by `(courier_id, store_id, entrance_time)`

H2 console:

- URL: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
- JDBC URL: `jdbc:h2:mem:courierdb;DB_CLOSE_DELAY=-1`
- User: `admin`
- Password: `admin`

## Kafka

Kafka is required for the main write path.

Current topics:

| Topic | Purpose |
| --- | --- |
| `courier-locations` | location update events |
| `store-entrance-events` | auxiliary store entrance events |
| `location-update-topic.dlq` | location update dead-letter topic |
| `store-entrance-topic.dlq` | store entrance dead-letter topic |

The Kafka message key is `courierId`, preserving per-courier ordering within a topic partition.

For deeper Kafka details, see [KAFKA_IMPLEMENTATION.md](KAFKA_IMPLEMENTATION.md).

## Cache And Redis

The active cache provider is Caffeine.

Current behavior:

- `StoreServiceImpl#getAllStores()` is cached with `@Cacheable("stores")`
- cache entries expire after 1 hour
- max cache size is 500
- `POST /api/courier/evict-cache` clears active caches

Redis is available through Docker and dependencies, but it is not the active cache provider. It is documented as future/distributed-cache infrastructure.

For deeper cache details, see [CACHE_REDIS_CAFFEINE.md](CACHE_REDIS_CAFFEINE.md).

## Logging

Logging is configured in:

```text
src/main/resources/logback-spring.xml
```

Default behavior:

- console logging for all profiles
- rolling file logging outside the `test` profile
- file path: `logs/courier-tracker.log`
- archived logs under `logs/archived`
- Kafka and Hibernate noise are kept quieter through logger levels

Useful debug run:

```sh
APP_LOG_LEVEL=DEBUG KAFKA_LOG_LEVEL=WARN ./gradlew bootRun
```

Follow file logs:

```sh
tail -f logs/courier-tracker.log
```

## Testing

Run all tests:

```sh
./gradlew clean test
```

If your shell defaults to a newer JDK, use Java 21 explicitly:

```sh
JAVA_HOME=/Library/Java/JavaVirtualMachines/corretto-21.0.7/Contents/Home ./gradlew clean test
```

Generate coverage:

```sh
./gradlew clean test jacocoTestReport
```

Test coverage includes:

- distance strategies
- courier location persistence
- total and last distance calculation
- store entrance re-entry rule
- Kafka producers and consumers
- Kafka JSON serialization
- core location-to-entrance integration flow
- OpenAPI endpoint availability
- Spring context startup

## Mock Coordinates

Sample courier route files are available under:

```text
src/main/resources/mock_coordinates
```

They can be used for manual testing against `POST /api/courier`.

## Reviewer Checklist

- `docker compose up -d` starts Kafka, Zookeeper, and Redis.
- `./gradlew bootRun` starts the application.
- Swagger UI opens at `/swagger-ui.html`.
- H2 contains the five stores from `stores.json`.
- `POST /api/courier` returns `202 Accepted`.
- First location near a store creates a store entrance.
- Re-entry to the same store within 1 minute is suppressed.
- Total distance endpoint returns a numeric meter value.
- `./gradlew clean test` passes on Java 21.
