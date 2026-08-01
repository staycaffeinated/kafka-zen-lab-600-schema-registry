# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```shell
./gradlew build              # compile, format, test (unit + integration), coverage
./gradlew bootRun            # run locally (Kafka expected at localhost:9092)
./gradlew test               # unit tests only
./gradlew integrationTest    # integration tests only
./gradlew spotlessApply      # format code (also runs automatically on build/check)
./gradlew jibDockerBuild     # build Docker image (kafka-lab-600-schema-registry:latest)
./gradlew dependencyUpdates  # check for dependency updates
./gradlew clean build sonar  # build with SonarQube coverage export
```

Run a single test class:
```shell
./gradlew test --tests "zen.kafka.ArchitectureTest"
./gradlew integrationTest --tests "zen.kafka.adapter.inbound.web.home.RootControllerIntegrationTest"
```

OpenAPI/Swagger UI when running locally: `http://localhost:8080/swagger-ui/index.html`

## Architecture

Hexagonal (Clean) architecture with four layers enforced by ArchUnit (`ArchitectureTest.java`):

```
domain → (nothing)
application → domain only
adapter → domain + application (no infrastructure)
infrastructure → domain + application (no adapters)
```

Package structure under `zen.kafka`:
- `domain` — pure domain model, no framework dependencies
- `application` — use-case logic, ports (outbound), domain exceptions
- `adapter.inbound.web` — REST controllers and request validation
- `adapter.outbound.messaging` — Kafka serdes, topology, `Schema.java` (topic/store registry)
- `infrastructure` — Spring config, `GlobalExceptionHandler` (RFC-7807 responses), utils, profiles

## Key Architecture Rules (enforced by ArchUnit)

- `@RestController` classes: must live in `zen.kafka.adapter.inbound..`, suffix `Controller`
- `@ControllerAdvice` classes: must live in `zen.kafka.infrastructure.advice..`
- `@Configuration` classes in `zen.kafka.infrastructure.config..`: suffix `Configuration`
- Exception classes: suffix `Exception`
- No field injection (`@Autowired` on fields is banned; use constructor injection)

## Testing

- **Unit tests**: `src/test/java` — use JUnit 5 + Mockito (via javaagent) + AssertJ
- **Integration tests**: `src/integrationTest/java` — extend `AbstractIntegrationTest`, use `@ActiveProfiles({TEST, INTEGRATION_TEST})`, real H2 DB, Testcontainers available for Kafka
- `AbstractIntegrationTest` wires `MockMvc` and `JsonMapper` via `@Autowired`
- Spotless (Palantir Java Format) runs automatically on `build`/`check` — always format before committing

## Kafka

- Topics and state stores are registered in `Schema.java` (`adapter.outbound.messaging.topology`)
- `TopicProvisioner` auto-creates all `Schema.ALL_TOPICS` on `ApplicationReadyEvent` (suitable for local dev; production topics should be provisioned via Terraform/Kubernetes)
- Custom Jackson serdes in `adapter.outbound.messaging.serdes`
- Avro schemas (`.avsc`) and generated classes live in the `avro-assets` submodule; the Bakdata Avro plugin compiles them there
- Kafka bootstrap: `localhost:9092` (dev); override via `spring.kafka.bootstrap-servers`

## Multi-Module Structure

The project is a Gradle multi-project build. Modules declared in `settings.gradle`:

| Module | Convention plugin | Purpose |
|---|---|---|
| `application` | `buildlogic.application-conventions` | Spring Boot application — REST, Kafka, domain logic |
| `avro-assets` | `buildlogic.library-conventions` | Avro schema definitions (`.avsc` files) and generated Java classes; exposes `avro` + `kafka-avro-serializer` as `api` dependencies |

`application` depends on `avro-assets` via `implementation(project(":avro-assets"))`. The Avro Bakdata plugin (`bakdata.avro.plugin`) is applied to `avro-assets`, not to `application`.

Avro source files live at `avro-assets/src/main/avro/`. Adding or modifying `.avsc` files should be done in that module.

## Adding a New Gradle Submodule

1. Create the submodule directory
2. Add `include "<module>"` to `settings.gradle`
3. Create `<module>/build.gradle` with the appropriate convention plugin (`buildlogic.library-conventions` or `buildlogic.application-conventions`)
4. Declare the dependency in the consuming module: `implementation(project(":<module>"))`

## Java Version

Defined in `.java-version` (default: `17`). Change that file to switch versions.
