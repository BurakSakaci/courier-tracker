# Courier Tracker

A Spring Boot application for tracking courier locations and calculating distances to nearby stores.

## Overview

- Accept streaming-like courier location updates: `courierId`, `lat`, `lng`, and server-side timestamp.
- Load store coordinates from `src/main/resources/stores.json` on startup.
- Persist courier locations.
- Detect store entrances when a courier is within the configured proximity threshold.
- Ignore same courier/same store re-entry within the configured re-entry window.
- Query total distance travelled by courier.
- Use at least two design patterns:
  - Strategy pattern for distance calculation.
  - Observer/listener pattern for store entrance event handling.

## Technology Stack

- Java 21
- Spring Boot 3.4.5
- Spring Web
- Spring Data JPA
- Spring Kafka
- Spring Cache with Caffeine
- Flyway
- H2 in-memory database
- Lombok
- Gradle
- JUnit 5, Mockito, Instancio

## Architecture

The main location flow is:

1. `POST /api/courier` receives a courier location update.
2. `LocationEventProducer` publishes the update to Kafka.
3. `LocationEventConsumer` consumes the update.
4. `CourierLocationService` persists the courier location.
5. `StoreService` checks loaded stores using the active distance strategy.
6. `StoreEntranceService` records a store entrance only when the re-entry rule allows it.
7. `GET /api/courier/total-distance/{courierId}` calculates total distance from persisted courier locations.

Store entrance events can also be published through `POST /api/courier/store-entrance`, but the primary case flow is location-update driven. Store entrance processing no longer creates artificial courier locations, so total distance is based only on real location updates.

## Project Structure

```text
courier-tracker/
├── src/main/java/com/sakaci/couriertracking/
│   ├── config/                  # App, Kafka, cache, properties, startup and store loading config
│   ├── controller/              # REST controllers
│   ├── domain/                  # DTOs, entities, repositories and constants
│   ├── event/                   # Kafka events, producers, consumers and listeners
│   ├── service/                 # Business services
│   └── strategy/                # Distance calculation strategies
├── src/main/resources/
│   ├── application.yml
│   ├── stores.json
│   ├── db/migration/
│   └── mock_coordinates/
├── src/test/java/               # Unit and integration tests
├── docker-compose.yml
├── Dockerfile
├── build.gradle
└── README.md
```

## Prerequisites

- Java 21
- Docker, for Kafka/Redis dependencies
- Gradle wrapper is included, so a local Gradle installation is not required

## Running Locally

Start Kafka, Zookeeper, and Redis:

```sh
docker compose up -d
```

Run the application:

```sh
./gradlew bootRun
```

The application starts on port `8080`.

Kafka is required for the main HTTP location flow because `POST /api/courier` publishes a location event and the consumer performs the actual persistence and store entrance detection.

## Quick Manual Test

Send a courier location exactly at a store:

```sh
curl -i -X POST http://localhost:8080/api/courier \
  -H "Content-Type: application/json" \
  -d '{
    "courierId": "courier-1",
    "lat": 40.9923307,
    "lng": 29.1244229
  }'
```

Send a second nearby update to create travelled distance:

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

The endpoint returns a raw number in meters.

## API Endpoints

### Courier APIs

#### Record Courier Location

```http
POST /api/courier
```

Request body:

```json
{
  "courierId": "courier-1",
  "lat": 40.9923307,
  "lng": 29.1244229
}
```

Response:

```http
202 Accepted
```

The endpoint publishes a Kafka location event. Persistence and store entrance detection happen asynchronously in the Kafka consumer.

#### Get Total Travel Distance

```http
GET /api/courier/total-distance/{courierId}
```

Response body:

```json
123.45
```

The value is total distance in meters.

#### Get Last Segment Distance

```http
GET /api/courier/last-distance/{courierId}
```

Response body:

```json
42.0
```

The value is the distance between the latest two recorded courier locations.

#### Publish Store Entrance Event

```http
POST /api/courier/store-entrance
```

Request body:

```json
{
  "courierId": "courier-1",
  "storeId": "123e4567-e89b-12d3-a456-426614174000"
}
```

Response:

```http
202 Accepted
```

This endpoint publishes a store entrance event. It is available as an auxiliary event endpoint; the main case behavior detects entrances from location updates.

#### Evict Caches

```http
POST /api/courier/evict-cache
```

Response:

```http
202 Accepted
```

### Distance Calculation APIs

#### List Strategies

```http
GET /api/distance-calculation/strategies
```

Example response:

```json
[
  "haversineStrategy",
  "vincentyStrategy"
]
```

#### Set Active Strategy

```http
POST /api/distance-calculation/strategy/{name}
```

Valid names are the registered Spring strategy bean names, currently:

- `haversineStrategy`
- `vincentyStrategy`

Example:

```sh
curl -X POST http://localhost:8080/api/distance-calculation/strategy/vincentyStrategy
```

Example response:

```text
Strategy set to: vincentyStrategy
```

### Actuator

- `GET /actuator/health`
- `GET /actuator/metrics`

## API Documentation

OpenAPI documentation is generated with Springdoc.

After starting the application, open:

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

Swagger UI includes the courier tracking endpoints, distance strategy endpoints, request examples, validation metadata, and expected response codes.

## Configuration

Configuration is managed in `src/main/resources/application.yml`. Key properties:

| Property | Default | Description |
| --- | --- | --- |
| `server.port` | `8080` | HTTP server port |
| `spring.datasource.url` | `jdbc:h2:mem:courierdb;DB_CLOSE_DELAY=-1` | H2 database URL |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Validate schema against Flyway migrations |
| `spring.kafka.bootstrap-servers` | `localhost:29092` | Kafka bootstrap server |
| `spring.cache.type` | `caffeine` | Cache provider |
| `app.store-data-file` | `classpath:stores.json` | Store coordinate source |
| `app.proximity-threshold-meters` | `100` | Store entrance detection radius |
| `app.reentry-minutes-threshold` | `1` | Same courier/same store re-entry suppression window |
| `app.kafka.topics.location-updates` | `courier-locations` | Kafka topic for courier location updates |
| `app.kafka.topics.store-entrances` | `store-entrance-events` | Kafka topic for store entrance events |

Thresholds are bound through `CourierTrackingProperties`, so changing `app.proximity-threshold-meters` or `app.reentry-minutes-threshold` changes runtime behavior.

## Logging

Logging is configured with `src/main/resources/logback-spring.xml`.

Default behavior:

- Console logs are enabled for every profile.
- Rolling file logs are enabled outside the `test` profile.
- File logs are written to `./logs/courier-tracker.log` by default.
- Archived logs are compressed under `./logs/archived`.
- Kafka, Hibernate SQL, JDBC bind values, and Hikari logs are quiet by default to keep application flow readable.
- Hibernate `show-sql` is disabled by default so SQL output goes through configured loggers when explicitly enabled.

Useful environment variables:

| Variable | Default | Description |
| --- | --- | --- |
| `APP_LOG_LEVEL` | `INFO` | Application package log level |
| `ROOT_LOG_LEVEL` | `INFO` | Root log level outside tests |
| `KAFKA_LOG_LEVEL` | `WARN` | Apache Kafka client log level |
| `SPRING_KAFKA_LOG_LEVEL` | `WARN` | Spring Kafka log level |
| `HIBERNATE_SQL_LOG_LEVEL` | `WARN` | Hibernate SQL logger level |
| `HIBERNATE_BIND_LOG_LEVEL` | `WARN` | Hibernate bind parameter logger level |
| `HIKARI_LOG_LEVEL` | `WARN` | HikariCP logger level |
| `LOG_PATH` | `./logs` | Directory for file logs |
| `LOG_FILE` | `./logs/courier-tracker.log` | Active log file path |
| `LOG_MAX_FILE_SIZE` | `20MB` | Max size of each rolled file |
| `LOG_HISTORY_DAYS` | `14` | Number of days to retain rolled logs |
| `LOG_TOTAL_SIZE_CAP` | `1GB` | Total cap for archived logs |

Example: follow application-level debug logs without Kafka noise:

```sh
APP_LOG_LEVEL=DEBUG KAFKA_LOG_LEVEL=WARN ./gradlew bootRun
```

## Database

Flyway creates three main tables:

- `stores`
- `courier_locations`
- `store_entrances`

The migration also defines indexes for:

- courier location lookup by `courier_id`
- courier location ordering by `(courier_id, timestamp)`
- store entrance lookup by `courier_id`
- store entrance lookup by `store_id`
- latest same courier/same store entrance lookup by `(courier_id, store_id, entrance_time)`

## H2 Console

The H2 console is enabled by default for local development:

- URL: [http://localhost:8080/h2-console](http://localhost:8080/h2-console)
- JDBC URL: `jdbc:h2:mem:courierdb;DB_CLOSE_DELAY=-1`
- User: `admin`
- Password: `admin`

## Running Tests

Run all tests:

```sh
./gradlew clean test
```

The suite includes unit tests plus integration-style coverage for the core case flow:

- store loading
- location persistence
- store entrance detection
- same-store re-entry suppression
- total distance calculation
- Kafka event JSON serialization/deserialization

Generate the JaCoCo report:

```sh
./gradlew clean test jacocoTestReport
```

Open the HTML report at:

```text
build/reports/jacoco/test/html/index.html
```

## Mock Coordinates

Sample route files are available under:

```text
src/main/resources/mock_coordinates
```

These can be used for manual testing against the courier location endpoint.

## Notes And Tradeoffs

- Total distance is calculated in application code by loading courier locations ordered by timestamp. This is simple and appropriate for the case scope.
- Store entrance detection currently scans the loaded store list and calculates distance in memory. This is acceptable for the small static store list provided in the case.
- Kafka is part of the runtime path. For a fully synchronous version, the controller could call the service directly, but this implementation intentionally models location updates as events.
