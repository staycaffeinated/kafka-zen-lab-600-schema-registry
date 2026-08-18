# kafka-zen-lab-600-schema-registry

A Spring Boot tutorial project that demonstrates two complementary practices for production-grade Kafka applications:

1. **Avro serialization with Confluent Schema Registry** — producers and consumers share a versioned schema contract enforced at runtime by the registry.
2. **Hexagonal (Clean) Architecture** — the domain model is completely free of Kafka and Spring dependencies; ArchUnit tests enforce layer boundaries at build time.

The domain scenario is a simple order-processing flow. Orders are submitted via a REST endpoint, published to Kafka as Avro-serialized records, and consumed by a `@KafkaListener` on the same topic.

---

## Contents

| Document | Description |
|---|---|
| [architecture.md](architecture.md) | System architecture, C4 context diagram, hexagonal layer model, package structure, ArchUnit rules, design decisions |
| [api.md](api.md) | REST endpoint contracts, Kafka topic contracts, Avro schema details, error response format |
| [development.md](development.md) | Developer setup, build tasks, testing strategy, coding conventions, SonarQube |

---

## Features

- **Avro message serialization** — `Order` messages are serialized with `KafkaAvroSerializer`; the Confluent Schema Registry stores and versions the schema
- **Schema Registry integration** — schema ID embedded in every message byte payload; consumers look up the schema by ID on first receipt
- **Dead-letter queue** — failed publishes are retried to `example-app.items.dlq`; `CRITICAL` log if the DLQ write also fails
- **Hexagonal architecture** — domain, application, adapter, and infrastructure layers with no upward or cross-layer dependencies
- **ArchUnit enforcement** — layer rules, naming conventions, and ban on field injection are verified as build-time tests
- **Async publishing** — `CompletableFuture`-based producer API with chained DLQ fallback
- **Manual ack mode** — offsets committed only after successful processing to prevent silent message loss
- **RFC 7807 error responses** — all HTTP errors return structured `application/problem+json` bodies
- **OpenAPI / Swagger UI** — interactive API docs available at runtime
- **Topic auto-provisioning** — topics are created at startup via Kafka Admin API (suitable for local dev)

---

## Technology Stack

| Component | Technology |
|---|---|
| Runtime | Java 21 |
| Framework | Spring Boot 4.1.0 |
| Messaging | Apache Kafka (spring-kafka) + Kafka Streams |
| Serialization | Avro 1.12.1 via Confluent KafkaAvroSerializer 7.8.0 |
| Schema Registry | Confluent Schema Registry 7.8.0 |
| Avro code generation | Bakdata Avro Gradle plugin 2.0.0 |
| Build tool | Gradle 9.6.1 (wrapper provided) |
| Code quality | Spotless (Palantir Java Format), Nebula Lint, SonarQube |
| Architecture testing | ArchUnit 1.3.0 |
| Test framework | JUnit 6.0.3, AssertJ 3.27.7, Mockito 5.23.0 |
| Integration testing | Testcontainers 2.0.5, Spring Boot Test |
| Containerization | Jib (Docker image, multi-arch: amd64 + arm64) |
| API documentation | SpringDoc OpenAPI 3.0.3 |
| Test data | Datafaker 2.7.0 |

---

## Prerequisites

| Requirement | Minimum version |
|---|---|
| Java | 21 (pinned via `.java-version`) |
| Gradle | 9.x (Gradle wrapper provided — no local install required) |
| Docker | Required for the Kafka / Schema Registry stack and `jibDockerBuild` |

---

## Quick Start

```bash
# 1. Start the Kafka stack (Confluent Platform — broker + Schema Registry + UI)
cd docker
docker compose -f docker-compose.confluent.yml up -d

# 2. Build and run the application
cd ..
./gradlew bootRun
```

The application starts on port **8080**.

To publish order events:

```bash
curl -s -X POST http://localhost:8080/orders/publish \
  -H "Content-Type: application/json" \
  -d '{"numberOfEvents": 3}'
```

Open the Kafka UI at **http://localhost:8080** (when using the Confluent stack) to browse topics, inspect messages, and view the registered Avro schema.

---

## Configuration Reference

All configuration lives in `application/src/main/resources/application.yml`.

| Property | Default | Description |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `spring.application.name` | `kafka-lab-600-schema-registry` | Application name; used as Kafka consumer group ID |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker address |
| `spring.kafka.producer.value-serializer` | `KafkaAvroSerializer` | Avro serializer for producer values |
| `spring.kafka.consumer.value-deserializer` | `KafkaAvroDeserializer` | Avro deserializer for consumer values |
| `SCHEMA_REGISTRY_URL` | `http://localhost:8081` | Schema Registry URL (env var override) |
| `spring.kafka.consumer.properties.specific.avro.reader` | `true` | Return generated `Order` class, not `GenericRecord` |
| `spring.kafka.listener.concurrency` | `2` | Number of concurrent consumer threads |
| `spring.kafka.producer.properties.acks` | `all` | Producer acknowledgment level |
| `spring.kafka.producer.properties.retries` | `10` | Producer retry count |

---

## Runtime Endpoints

| Endpoint | Method | Description |
|---|---|---|
| `/` | GET | Root health check — returns HTTP 200 |
| `/orders/publish` | POST | Publish N `OrderEvent` messages to Kafka |
| `/swagger-ui/index.html` | GET | Interactive Swagger UI |
| `/api-docs` | GET | OpenAPI JSON specification |
| `/actuator/health` | GET | Spring Boot Actuator health check |
| `/actuator/health/liveness` | GET | Kubernetes liveness probe |
| `/actuator/health/readiness` | GET | Kubernetes readiness probe |

---

## Building a Docker Image

```bash
./gradlew jibDockerBuild
```

Image tagged `kafka-zen-lab-600-schema-registry:latest` and `kafka-zen-lab-600-schema-registry:1.0.0`.
Multi-arch build: `linux/amd64` + `linux/arm64`.

Run with the Confluent compose stack:

```bash
cd docker
docker compose -f docker-compose.confluent.yml up -d
```

The application container listens on host port **3600** (maps to container port 8080) in the Confluent stack to avoid collision with the Kafka UI.

---

## Checking for Dependency Updates

```bash
./gradlew dependencyUpdates
```
