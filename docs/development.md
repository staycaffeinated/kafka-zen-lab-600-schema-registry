# Development Guide

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| Java | 21 | The project pins the JVM version in `.java-version`. Gradle toolchain support downloads a matching JDK automatically if one is not locally available. |
| Gradle | 9.x | A Gradle wrapper (`gradlew`) is provided — no local Gradle installation is required. |
| Docker | Any recent version | Required for the Kafka / Schema Registry stack and `jibDockerBuild`. |

---

## Environment Setup

```bash
# Verify Java version
java -version   # should show 21.x

# Make the wrapper executable (first time on macOS/Linux)
chmod +x ./gradlew

# Confirm the build works (compiles, formats, runs all tests)
./gradlew build
```

The `.java-version` file at the project root controls the toolchain version. To switch Java versions, change the number in that file; Gradle provisions the correct JDK automatically via the Foojay Toolchain Resolver.

---

## Running the Infrastructure

Two Docker Compose stacks are provided in the `docker/` directory.

### Confluent Platform

Includes: Kafka broker (KRaft, no ZooKeeper), Confluent Schema Registry, Kafka Connect, and Kafka UI.

```bash
cd docker
docker compose -f docker-compose.confluent.yml up -d
```

| Port | Service |
|---|---|
| 9092 | Kafka broker (host access) |
| 8081 | Confluent Schema Registry |
| 8083 | Kafka Connect |
| 8080 | Kafka UI (provectuslabs/kafka-ui) |

The Spring application runs on port **3600** (mapped to container port 8080) when started inside this stack to avoid collision with Kafka UI.

### Redpanda

Includes: Redpanda broker (built-in Schema Registry), Redpanda Console, and Kafka Connect.

```bash
cd docker
docker compose -f docker-compose.redpanda.yml up -d
```

| Port | Service |
|---|---|
| 9092 | Redpanda broker (host access) |
| 8081 | Redpanda Schema Registry |
| 8082 | Redpanda Pandaproxy (REST proxy) |
| 8080 | Redpanda Console |
| 8083 | Kafka Connect |

Redpanda is a Kafka-compatible broker written in C++. No JVM required; it starts faster than Confluent's stack. The Schema Registry API is fully compatible with Confluent's.

The Spring application runs on port **10600** when started in the Redpanda stack.

### Schema Registry URL

The application reads the Schema Registry URL from the `SCHEMA_REGISTRY_URL` environment variable (default: `http://localhost:8081`). Both Confluent and Redpanda expose the Schema Registry on port 8081, so no environment variable override is needed for local development.

---

## Project Structure

```
kafka-zen-lab-600-schema-registry/          Root project
├── build.gradle                             Root: Jacoco aggregation, Sonar, Nebula lint
├── settings.gradle                          Declares :application and :avro-assets
├── gradle.properties                        JVM and Sonar property overrides
├── .java-version                            Java toolchain version pin (21)
├── gradle/
│   ├── libs.versions.toml                   Version catalog
│   ├── wrapper/                             Gradle 9.6.1 wrapper JAR and properties
│   └── plugins/                             Convention plugins (buildlogic.*)
├── application/                             Spring Boot application subproject
│   ├── build.gradle
│   └── src/
│       ├── main/java/zen/kafka/             Production source
│       ├── main/resources/                  application.yml, ValidationMessages.properties
│       ├── test/java/zen/kafka/             Unit tests (including ArchitectureTest)
│       ├── testFixtures/java/               Shared test fixtures
│       └── integrationTest/java/zen/kafka/  Integration tests
├── avro-assets/                             Avro schemas and generated classes
│   ├── build.gradle                         Applies bakdata.avro.plugin
│   └── src/main/avro/Order.avsc            Avro schema source
└── docker/
    ├── docker-compose.confluent.yml
    └── docker-compose.redpanda.yml
```

### Convention Plugins

Reusable Gradle logic lives in `gradle/plugins/`. Key convention plugins applied to the subprojects:

| Plugin | Responsibility |
|---|---|
| `buildlogic.application-conventions` | Java toolchain, source compatibility, application plugin |
| `buildlogic.library-conventions` | Java toolchain for library modules (applied to `avro-assets`) |
| `buildlogic.integration-test` | Defines the `integrationTest` JVM test suite |
| `buildlogic.subproject-configurations` | Sonar JaCoCo XML path wiring across subprojects |

---

## Build Tasks

### Common Commands

```bash
# Compile, apply formatting, run all unit + integration tests, generate coverage
./gradlew build

# Unit tests only
./gradlew test

# Integration tests only
./gradlew integrationTest

# Run a single test class (unit)
./gradlew test --tests "zen.kafka.ArchitectureTest"

# Run a single integration test class
./gradlew integrationTest --tests "zen.kafka.adapter.inbound.web.home.RootControllerIntegrationTest"

# Start the application locally
./gradlew bootRun

# Build Docker image via Jib (multi-arch: amd64 + arm64)
./gradlew jibDockerBuild

# Apply Spotless code formatting
./gradlew spotlessApply

# Check formatting without modifying files
./gradlew spotlessCheck

# Check for outdated dependencies
./gradlew dependencyUpdates

# Export coverage to SonarQube
./gradlew clean build sonar

# Generate aggregated JaCoCo coverage reports
./gradlew testCodeCoverageReport integrationTestCodeCoverageReport
```

### Task Dependency Graph

```
check
 ├── test                              (unit tests)
 ├── integrationTest                   (integration tests)
 ├── spotlessCheck                     (formatting verification)
 ├── testCodeCoverageReport
 └── integrationTestCodeCoverageReport
```

---

## Testing Strategy

The project has two tiers of tests.

### Tier 1: Unit Tests (`src/test/`)

Fast tests that run without an external broker or Spring context (unless a slice annotation is used). They test a single class or a small collaborating group.

| Test class | What it tests |
|---|---|
| `ArchitectureTest` | ArchUnit layer dependency rules and naming conventions — verifies the hexagonal architecture contract |
| `OrderEventPublisherTest` | Publish flow: topic routing, Avro mapping, DLQ fallback on exception |
| `OrderMapperTest` | `OrderEvent` → `Order` (Avro) mapping correctness |
| `OrderTopicRouterTest` | Topic routing logic — correct topic per event state |
| `KafkaSendProtocolTest` | `KafkaTemplate` wrapper behavior |
| `OrderEventSupplierTest` | Datafaker-based event generation produces valid `OrderEvent` instances |
| `JacksonSerializerTest` / `JacksonDeserializerTest` | Jackson serde round-trip correctness |
| `TopicProvisionerTest` | Verifies topic creation is triggered on `ApplicationReadyEvent` |
| `MessageDeliveryServiceTest` | Use-case service: calls supplier and publisher the correct number of times |
| `GlobalExceptionHandlerTest` | Exception-to-HTTP-status and RFC-7807 body shape |
| `OrderEventTest` | Domain record construction and status enum |
| `AlphabeticValidatorTest` / `ResourceIdValidatorTest` / `SearchTextValidatorTest` | Custom constraint validators |
| `LocalDateConverterTest` | Date conversion utility |
| `ResourceIdGeneratorTest` | Resource ID generation format |

### Tier 2: Integration Tests (`src/integrationTest/`)

Integration tests load a full Spring application context with `@SpringBootTest`. They verify that Spring wiring is correct and that HTTP + Kafka listener endpoints behave as expected.

| Test class | Focus area |
|---|---|
| `ApplicationIntegrationTest` | Spring context loads without errors |
| `RootControllerIntegrationTest` | `GET /` returns HTTP 200 |
| `RootControllerExceptionHandlerIntegrationTest` | RFC-7807 error body shape via `MockMvc` |
| `OrderControllerIntegrationTest` | `POST /orders/publish` triggers message delivery |
| `MessageDeliveryServiceIntegrationTest` | End-to-end wiring: controller → service → publisher |

All integration tests extend `AbstractIntegrationTest`, which wires `MockMvc` and `JsonMapper` via `@Autowired` and applies the `TEST` and `INTEGRATION_TEST` Spring profiles.

---

## Coding Conventions

### Domain Layer Rules

The `domain` package (`zen.kafka.domain`) must not import from Spring, Kafka, Avro, infrastructure, or adapter packages. ArchUnit enforces this at build time.

When adding new domain classes:
- Use Java records for immutable value types.
- Keep the domain entirely free of framework annotations.
- Place domain event enums as nested types inside the event record to avoid name collisions with Avro-generated enums (see `OrderEvent.OrderStatus` vs the generated `zen.kafka.adapter.shared.avro.OrderStatus`).

### Application Layer Rules

Application services implement use-case interfaces from the `application.port.inbound` package. They must not import from `adapter` or `infrastructure`. The application layer defines **outbound ports** (interfaces in `application.port.outbound`) that are implemented by adapters.

### Adding a New Topic

1. Add the topic name constant to `Schema.Topics`.
2. Include the constant in `Schema.ALL_TOPICS` to have `TopicProvisioner` auto-create it at startup.
3. If the topic carries Avro messages, add or reference the schema in `avro-assets/src/main/avro/`.

### Adding a New Avro Schema

1. Create the `.avsc` file in `avro-assets/src/main/avro/`.
2. Run `./gradlew :avro-assets:build` — the Bakdata plugin generates the Java class into `avro-assets/build/generated-main-avro-java/`.
3. Never edit generated Java files directly.
4. If you need a domain representation, create a corresponding record in `zen.kafka.domain` and a mapper in the adapter layer.

### Adding a New Hexagonal Layer Component

When adding a new use case or integration point, follow this sequence:

1. **Domain** — add any new domain events or value objects.
2. **Application port** — define the inbound use-case interface and/or outbound port interface.
3. **Application service** — implement the use-case interface; depend only on the outbound port interface.
4. **Adapter** — implement the outbound port interface (or add a new inbound adapter); depend on the domain and application packages.
5. **Infrastructure** — add Spring `@Configuration` if needed to wire new beans; never import from adapter packages.

### Serialization

The project includes `JacksonSerializer<T>` and `JacksonDeserializer<T>` in the adapter layer (`adapter.outbound.messaging.serdes`) for JSON-based Kafka messages. For Avro messages (the primary path), `KafkaAvroSerializer` / `KafkaAvroDeserializer` from the Confluent library are used and configured via `application.yml`.

### Exception Handling

Custom exceptions extend `RuntimeException` and live in `zen.kafka.application.shared.exceptions`. All exception class names must end with `Exception` (enforced by ArchUnit). The `GlobalExceptionHandler` in `infrastructure.advice` maps them to HTTP status codes.

| Exception | HTTP status |
|---|---|
| `BadRequestException` | 400 |
| `ResourceNotFoundException` | 404 |
| `UnprocessableEntityException` | 422 |

### Code Formatting

Spotless is configured to enforce Palantir Java Format. The check runs automatically as part of `build`. Before committing:

```bash
./gradlew spotlessApply
```

---

## SonarQube Integration

```bash
# Start a local SonarQube container
docker run -d --name sonarqube \
  -e SONAR_ES_BOOTSTRAP_CHECKS_DISABLE=true \
  -p 9000:9000 sonarqube:latest
```

Update `gradle.properties` with your SonarQube host, token, and project key, then:

```bash
./gradlew clean build sonar
```

The project key and name are configured in `application/build.gradle`:

```groovy
sonar {
    properties {
        property "sonar.projectName", "kafka-lab-600-schema-registry"
        property "sonar.projectKey",  "kafka-lab-600-schema-registry"
    }
}
```

Coverage data from both `test` and `integrationTest` suites is aggregated and uploaded via the `jacoco-report-aggregation` configuration in the root `build.gradle`.

### Sample Report

![SonarQube report](images/sonar-report-zen-lab-600.png)

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `SCHEMA_REGISTRY_URL` | `http://localhost:8081` | Confluent / Redpanda Schema Registry URL |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address |
| `DB_USERNAME` | `root` | H2 datasource username |
| `DB_PASSWORD` | `secret` | H2 datasource password |
