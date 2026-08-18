# Architecture

## Overview

`kafka-zen-lab-600-schema-registry` is a multi-module Spring Boot application that demonstrates two architectural practices:

1. **Avro + Schema Registry** — a Confluent Schema Registry instance stores and versions Avro schemas; producers and consumers negotiate the schema at runtime via schema IDs embedded in every message.
2. **Hexagonal (Ports and Adapters) Architecture** — the domain core is isolated from all framework dependencies; ArchUnit tests enforce layer boundaries at build time.

---

## System Context

```mermaid
C4Context
    title System Context — kafka-zen-lab-600-schema-registry

    Person(client, "HTTP Client", "Any client that POST /orders/publish to trigger event publishing")

    System(app, "kafka-zen-lab-600-schema-registry", "Publishes OrderEvent messages to Kafka as Avro records and consumes them from the orders-received topic")

    System_Ext(kafka, "Apache Kafka / Redpanda", "Message broker — stores topic data")
    System_Ext(registry, "Confluent Schema Registry", "Stores and versions Avro schemas; issues schema IDs")
    System_Ext(ui, "Kafka UI / Redpanda Console", "Browser-based topic and schema browser")

    Rel(client, app, "POST /orders/publish", "HTTP/JSON")
    Rel(app, kafka, "Produces Avro records to orders-received, orders-validated; DLQ to items.dlq")
    Rel(app, registry, "Registers schemas on first publish; resolves schema IDs on consume")
    Rel(kafka, app, "KafkaListener consumes from orders-received")
    Rel(ui, kafka, "Reads topic metadata and messages")
    Rel(ui, registry, "Reads registered schemas")
```

---

## Hexagonal Architecture Model

The application follows a strict four-layer hexagonal model. Each layer has exactly one direction it may depend on; no upward or cross-layer imports are permitted.

```
┌─────────────────────────────────────────────────────────┐
│  infrastructure  (Spring @Configuration, advice, utils)  │
│         ↕ (depends on domain + application only)         │
├─────────────────────────────────────────────────────────┤
│  adapter  (REST controllers, Kafka producer/consumer)    │
│         ↕ (depends on domain + application only)         │
├─────────────────────────────────────────────────────────┤
│  application  (use-case interfaces + service impls)      │
│         ↕ (depends on domain only)                       │
├─────────────────────────────────────────────────────────┤
│  domain  (pure model — zero framework imports)           │
└─────────────────────────────────────────────────────────┘
```

### Why this structure matters for Kafka applications

All Kafka-specific code (`@KafkaListener`, `KafkaTemplate`, topic names, Avro classes) lives in the **adapter** layer. The domain knows nothing about Kafka, Avro, or Spring. Replacing Kafka with another broker, or swapping Avro for JSON, requires changes only in the adapter and infrastructure layers.

---

## Kafka Message Flow

```mermaid
flowchart LR
    subgraph REST ["Inbound — REST"]
        C["OrderController\nPOST /orders/publish"]
    end

    subgraph AppLayer ["Application Layer"]
        UC["MessageDeliveryUseCase\n(interface)"]
        SVC["MessageDeliveryService\n(impl)"]
    end

    subgraph AdapterOut ["Outbound Adapter — Kafka"]
        PUB["OrderEventPublisher\n(EventPublisher port impl)"]
        MAP["OrderMapper\nOrderEvent → Order (Avro)"]
        RT["OrderTopicRouter\nroutes to topic or DLQ"]
        PROD["KafkaSendProtocol\n(KafkaTemplate wrapper)"]
    end

    subgraph Kafka ["Kafka Topics"]
        T1["example-app.orders.received"]
        DLQ["example-app.items.dlq"]
    end

    subgraph AdapterIn ["Inbound Adapter — Kafka"]
        CON["OrderConsumer\n@KafkaListener"]
    end

    subgraph SR ["Confluent Schema Registry"]
        REG[":8081\nschema registration\nschema ID lookup"]
    end

    C --> UC
    UC --> SVC
    SVC --> PUB
    PUB --> MAP
    PUB --> RT
    PUB --> PROD
    PROD -- "Avro bytes (schema ID prefix)" --> T1
    PROD -- "on primary failure" --> DLQ
    PROD -- "registers schema on first send" --> REG
    T1 -- "KafkaListener" --> CON
    CON -- "resolves schema ID" --> REG
```

### Step-by-step flow

1. `POST /orders/publish {"numberOfEvents": 3}` arrives at `OrderController`.
2. `OrderController` calls `MessageDeliveryUseCase.publishMessages(3)` — the use-case port, not the service directly.
3. `MessageDeliveryService` calls `OrderEventSupplier.nextEvent()` to generate a random `OrderEvent` (domain record).
4. `OrderEventPublisher` maps `OrderEvent → Order` (Avro `SpecificRecord`) via `OrderMapper`, routes to the correct topic, and calls `KafkaSendProtocol.send()`.
5. `KafkaAvroSerializer` checks its local schema cache. On miss, it `POST`s the schema to the Schema Registry and receives back a schema ID (e.g. `1`). The ID is prepended to the Avro byte payload as a 5-byte magic + ID header.
6. The message lands on `example-app.orders.received`.
7. `OrderConsumer` receives the `ConsumerRecord<String, Order>`. `KafkaAvroDeserializer` reads the schema ID, fetches the schema from the registry (cached after first fetch), and deserializes the payload into an `Order` instance.

---

## Gradle Multi-Module Structure

```
kafka-zen-lab-600-schema-registry/      Root project
├── build.gradle                         Jacoco aggregation, Sonar, Nebula lint
├── settings.gradle                      Declares :application and :avro-assets subprojects
├── gradle/
│   ├── libs.versions.toml               Version catalog — all dependency versions and aliases
│   ├── wrapper/                         Gradle 9.6.1 wrapper
│   └── plugins/                         Convention plugins (buildlogic.*)
├── application/                         Spring Boot application subproject
│   └── src/main/java/zen/kafka/
├── avro-assets/                         Avro schema definitions and generated classes
│   └── src/main/avro/Order.avsc
└── docker/
    ├── docker-compose.confluent.yml     Confluent Platform stack
    └── docker-compose.redpanda.yml      Redpanda stack
```

### Module Roles

| Module | Convention Plugin | Purpose |
|---|---|---|
| `application` | `buildlogic.application-conventions` | Spring Boot app — REST, Kafka, domain, service, infrastructure |
| `avro-assets` | `buildlogic.library-conventions` | Avro `.avsc` schemas + Bakdata code generation; exposes `avro` + `kafka-avro-serializer` as `api` deps |

`application` depends on `avro-assets`:

```groovy
// application/build.gradle
implementation(project(":avro-assets"))
```

The Bakdata Avro plugin runs only in `avro-assets`, keeping generated code and the plugin classpath out of the main application build.

---

## Package Structure

```
zen.kafka
├── domain
│   ├── events/
│   │   └── OrderEvent          Pure domain record. No framework deps.
│   │       OrderStatus         Enum nested in OrderEvent (avoids name clash with Avro-generated OrderStatus)
│   └── shared/
│       ├── Mapper<A,B>         Generic mapping interface
│       ├── ResourceIdAware     Marker interface
│       └── ResourceIdFormat    Regex constant for resource ID format
│
├── application
│   ├── port/inbound/
│   │   ├── MessageDeliveryUseCase   Use-case interface consumed by OrderController
│   │   └── EventSupplier<T>         Supplier interface for generating domain events
│   ├── port/outbound/
│   │   └── EventPublisher<T>        Outbound port — implemented by OrderEventPublisher in adapter layer
│   ├── services/
│   │   └── MessageDeliveryService   Use-case implementation; calls EventPublisher + EventSupplier
│   └── shared/
│       ├── exceptions/              BadRequestException, ResourceNotFoundException, UnprocessableEntityException
│       ├── port/outbound/           AbstractDataStore, ResourceIdSupplier
│       └── validation/              OnCreate, OnUpdate (validation group markers)
│
├── adapter
│   ├── inbound/
│   │   ├── messaging/
│   │   │   └── OrderConsumer        @KafkaListener on orders-received; receives Avro Order records
│   │   ├── scheduling/
│   │   │   └── OrderEventScheduler  Scheduled event generation (demo purposes)
│   │   ├── suppliers/
│   │   │   └── OrderEventSupplier   Implements EventSupplier<OrderEvent> using Datafaker
│   │   └── web/
│   │       ├── home/RootController  GET / → HTTP 200
│   │       ├── orders/
│   │       │   ├── OrderController          POST /orders/publish
│   │       │   └── PublishOrdersRequest     Request record
│   │       └── validation/                  @Alphabetic, @ResourceId, @SearchText custom constraints
│   ├── outbound/
│   │   └── messaging/
│   │       ├── OrderEventPublisher  Implements EventPublisher<OrderEvent>; Avro mapping + send + DLQ fallback
│   │       ├── OrderMapper          OrderEvent → Order (Avro SpecificRecord) via Mapper<A,B>
│   │       ├── OrderTopicRouter     Routes OrderEvent to primary topic or DLQ
│   │       ├── KafkaSendProtocol    Implements SendOrderProtocol via KafkaTemplate
│   │       ├── SendOrderProtocol    Interface for sending Order records
│   │       ├── TopicRouter          Interface: route(event) + dlqTopic()
│   │       ├── serdes/
│   │       │   ├── JacksonSerializer<T>
│   │       │   ├── JacksonDeserializer<T>
│   │       │   └── SerdesFactory
│   │       └── topology/
│   │           ├── Schema           Topic and state store name constants (single source of truth)
│   │           └── TopicProvisioner Creates all Schema.ALL_TOPICS on ApplicationReadyEvent
│   └── shared/outbound/
│       └── UpdateAwareConverter
│
└── infrastructure
    ├── advice/
    │   └── GlobalExceptionHandler   @ControllerAdvice; RFC-7807 error responses
    ├── config/
    │   ├── KafkaAdminConfiguration
    │   ├── KafkaConsumerConfiguration   ConcurrentKafkaListenerContainerFactory, DefaultErrorHandler, FixedBackOff
    │   ├── KafkaProducerConfiguration   Auto-configured from application.yml
    │   ├── DateTimeFormatConfiguration
    │   ├── ExecutorConfiguration
    │   ├── JacksonConfiguration
    │   ├── LocalDateConverter
    │   ├── ResourceIdSupplierConfiguration
    │   └── WebMvcConfiguration
    ├── profiles/
    │   └── SpringProfiles              TEST, INTEGRATION_TEST constants
    └── utils/
        └── ResourceIdGenerator
```

---

## ArchUnit — Architecture as Tests

`ArchitectureTest.java` (runs as a unit test on every build) asserts the following invariants:

### Layer dependency rules

| Rule | Description |
|---|---|
| `domain_must_not_depend_on_other_layers` | `zen.kafka.domain..` has no imports from application, adapter, or infrastructure |
| `application_must_not_depend_on_outer_layers` | `zen.kafka.application..` has no imports from adapter or infrastructure |
| `adapters_must_not_depend_on_infrastructure` | `zen.kafka.adapter..` has no imports from infrastructure |
| `infrastructure_must_not_depend_on_adapters` | `zen.kafka.infrastructure..` has no imports from adapter |

### Naming conventions

| Rule | Assertion |
|---|---|
| `rest_controllers_must_be_suffixed_controller` | All `@RestController` classes end with `Controller` |
| `rest_controllers_must_reside_in_adapter_inbound` | All `@RestController` classes live in `zen.kafka.adapter.inbound..` |
| `controller_advice_must_reside_in_infrastructure_advice` | All `@ControllerAdvice` classes live in `zen.kafka.infrastructure.advice..` |
| `configuration_classes_must_be_suffixed_configuration` | All `@Configuration` classes in `zen.kafka.infrastructure.config..` end with `Configuration` |
| `exception_classes_must_be_suffixed_exception` | All `Exception` subclasses in `zen.kafka..` end with `Exception` |

### Spring best practices

| Rule | Assertion |
|---|---|
| `no_field_injection` | No fields in `zen.kafka..` are annotated with `@Autowired` — constructor injection only |

---

## Design Decisions

| Decision | Rationale |
|---|---|
| **Avro over JSON for Kafka messages** | Schema is versioned and enforced by the registry; binary encoding is compact; code generation eliminates manual deserialization; schema evolution rules prevent breaking changes |
| **Separate `avro-assets` module** | Generated Avro classes and the Bakdata plugin are isolated from the main application classpath. The application sees only the `api`-exposed `avro` and `kafka-avro-serializer` dependencies. Keeps the main build clean and avoids classloader conflicts. |
| **`OrderEvent` (domain) vs `Order` (Avro)** | The domain record is free of Avro annotations. `OrderMapper` in the adapter layer translates between the two. This means the domain model is not coupled to the wire format. |
| **Constructor injection only** | `@Autowired` on fields is banned by ArchUnit. Constructor injection makes dependencies explicit and simplifies testing without a Spring context. |
| **`MANUAL_IMMEDIATE` ack mode** | Offsets are committed only after the consumer has processed the record, preventing silent message loss on restart. |
| **`FixedBackOff(1000ms, 3)` with non-retriable exception list** | Transient errors retry three times with a 1-second pause. Programming errors (`NullPointerException`, `IllegalArgumentException`) go straight to the error handler without retrying. |
| **DLQ fallback in `OrderEventPublisher`** | On primary topic send failure, the publisher attempts to write to `example-app.items.dlq`. If the DLQ write also fails, the exception is suppressed onto the original and logged as `CRITICAL`. |
| **`Schema.java` as topic/store registry** | A single class is the source of truth for all topic and store name constants, preventing string duplication and typos across producers, consumers, and tests. |
| **`TopicProvisioner` for local dev** | Auto-creating topics on `ApplicationReadyEvent` removes the need to pre-provision locally. In production, provision topics via Terraform or a Kubernetes operator instead. |
