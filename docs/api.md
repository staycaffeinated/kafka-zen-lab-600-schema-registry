# API Reference

This application exposes two types of contracts: a small REST API for triggering event publishing, and a set of Kafka topic contracts that define the message schemas and routing rules. All error responses follow **RFC 7807 Problem Details** (`application/problem+json`).

---

## REST API

### Base URL

```
http://localhost:8080/
```

### Interactive Documentation

When the application is running:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`

---

### Endpoints

#### GET /

Root health check. Returns HTTP 200 with an empty body.

```
GET / HTTP/1.1
Host: localhost:8080
Accept: application/json

HTTP/1.1 200 OK
Content-Type: application/json
```

---

#### POST /orders/publish

Publish one or more `OrderEvent` messages to Kafka. Each event is serialized as an Avro `Order` record and sent to the `example-app.orders.received` topic.

```
POST /orders/publish HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "numberOfEvents": 3
}
```

**Request body:**

| Field | Type | Required | Description |
|---|---|---|---|
| `numberOfEvents` | integer | yes | Number of `OrderEvent` messages to generate and publish. Must be > 0 to trigger any publishing. |

**Response:**

```
HTTP/1.1 200 OK
```

Empty body on success. Publishing is fire-and-forget — the response returns before broker acknowledgment.

**Example:**

```bash
curl -s -X POST http://localhost:8080/orders/publish \
  -H "Content-Type: application/json" \
  -d '{"numberOfEvents": 5}'
```

---

#### GET /actuator/health

Spring Boot Actuator health check.

```
HTTP/1.1 200 OK
Content-Type: application/vnd.spring-boot.actuator.v3+json

{ "status": "UP" }
```

#### GET /actuator/health/liveness

Kubernetes liveness probe. Returns `UP` as long as the application process is running.

#### GET /actuator/health/readiness

Kubernetes readiness probe. Returns `UP` when the application is ready to serve traffic.

---

### Error Response Format

All HTTP errors use RFC 7807 Problem Details:

```json
{
  "type": "about:blank",
  "title": "The request cannot be processed",
  "status": 400,
  "detail": "Descriptive message about what went wrong"
}
```

Constraint violation errors include an `errors` array:

```json
{
  "type": "about:blank",
  "title": "The request cannot be processed",
  "status": 400,
  "errors": [
    {
      "reason": "must not be null",
      "invalid value": "null",
      "class": "PublishOrdersRequest",
      "method": "numberOfEvents"
    }
  ]
}
```

| HTTP Status | Triggered by |
|---|---|
| 400 Bad Request | `BadRequestException`, `ConstraintViolationException` |
| 404 Not Found | `ResourceNotFoundException` |
| 422 Unprocessable Entity | `UnprocessableEntityException`, `DataIntegrityViolationException`, `MissingServletRequestParameterException`, `MethodArgumentTypeMismatchException` |
| 500 Internal Server Error | Uncaught `RuntimeException` |
| 503 Service Unavailable | `SQLException` |

---

## Kafka Topic Contracts

### Topic Inventory

| Topic | Direction | Name |
|---|---|---|
| Orders Received | inbound + consumer | `example-app.orders.received` |
| Orders Validated | outbound (not yet consumed) | `example-app.orders.validated` |
| Dead Letter Queue | outbound (on publish failure) | `example-app.items.dlq` |

All topics are registered in `Schema.java` and auto-created at startup by `TopicProvisioner`. In production, provision topics via Terraform or a Kubernetes operator; set `missing-topics-fatal: false` in `application.yml` is already configured as a safety net.

---

### Avro Schema: Order

Defined in `avro-assets/src/main/avro/Order.avsc`. Compiled into `zen.kafka.adapter.shared.avro.Order` by the Bakdata Avro plugin.

```json
{
  "type": "record",
  "name": "Order",
  "namespace": "zen.kafka.adapter.shared.avro",
  "fields": [
    { "name": "order_id",    "type": "string" },
    { "name": "customer_id", "type": "string" },
    { "name": "product_id",  "type": "string" },
    { "name": "quantity",    "type": "int" },
    {
      "name": "price",
      "type": {
        "type": "bytes",
        "logicalType": "decimal",
        "precision": 10,
        "scale": 2
      }
    },
    { "name": "currency",      "type": "string", "default": "USD" },
    { "name": "created_at_ms", "type": "long" },
    {
      "name": "status",
      "type": {
        "type": "enum",
        "name": "OrderStatus",
        "symbols": ["PENDING", "PAID", "SHIPPED", "CANCELLED"]
      },
      "default": "PENDING"
    }
  ]
}
```

**Field notes:**

| Field | Type | Notes |
|---|---|---|
| `order_id` | string | Primary identifier; used as the Kafka record key |
| `customer_id` | string | Customer identifier |
| `product_id` | string | Product identifier |
| `quantity` | int | Number of units ordered |
| `price` | bytes (decimal 10,2) | Monetary value — `decimal` logical type is safe for currency |
| `currency` | string | Defaults to `"USD"` — backward-compatible default |
| `created_at_ms` | long | Epoch milliseconds; stamped by the producer at publish time |
| `status` | enum | Defaults to `"PENDING"` — backward-compatible default |

---

### Schema Registry Wire Format

Every Avro message produced by `KafkaAvroSerializer` is prefixed with a 5-byte header before the Avro payload:

```
Byte 0:     Magic byte — always 0x00
Bytes 1-4:  Schema ID (4-byte big-endian integer)
Bytes 5+:   Avro-encoded payload
```

The schema ID is issued by the Confluent Schema Registry on first registration.
Consumers read the ID, fetch the schema (or use a local cache), and deserialize the payload.

---

### Schema Registration Flow

```
First produce to example-app.orders.received
  │
  ├─ KafkaAvroSerializer checks local schema cache → miss
  ├─ POST /subjects/example-app.orders.received-value/versions
  │    to Schema Registry at http://localhost:8081
  │    → returns { "id": 1 }
  ├─ Serializes: [0x00][0x00 0x00 0x00 0x01][avro-payload]
  └─ Sends record to broker

Subsequent produces
  └─ Schema ID served from local cache — no HTTP round-trip

First consume from example-app.orders.received
  ├─ KafkaAvroDeserializer reads magic byte (0x00) + schema ID (1)
  ├─ GET /schemas/ids/1 from Schema Registry → returns schema JSON
  └─ Deserializes payload into Order (specific.avro.reader=true)

Subsequent consumes
  └─ Schema served from local deserializer cache
```

---

### Topic: example-app.orders.received

Produced by: `OrderEventPublisher` (via `KafkaSendProtocol`)
Consumed by: `OrderConsumer`

| Attribute | Value |
|---|---|
| Key | `orderId` (String) |
| Value | `Order` — Avro `SpecificRecord` |
| Serialization | `KafkaAvroSerializer` / `KafkaAvroDeserializer` |
| Schema subject | `example-app.orders.received-value` |

The key is the `orderId` field from the domain `OrderEvent`. All messages for the same order ID land on the same partition.

**Example (decoded):**

```json
{
  "order_id": "RES-A1B2C3",
  "customer_id": "CUST-9876",
  "product_id": "PROD-001",
  "quantity": 2,
  "price": "49.99",
  "currency": "USD",
  "created_at_ms": 1750000000000,
  "status": "PENDING"
}
```

---

### Topic: example-app.orders.validated

Intended for downstream services that consume validated orders. This topic is declared in `Schema.Topics` and auto-created, but no producer or consumer targeting it is implemented in this tutorial.

| Attribute | Value |
|---|---|
| Key | — |
| Value | — |
| Purpose | Placeholder for downstream routing of validated orders |

---

### Topic: example-app.items.dlq

Dead-letter queue. Receives messages that failed to be published to the primary topic.

| Attribute | Value |
|---|---|
| Key | `orderId` (String) — same key as the failed primary message |
| Value | `Order` — same Avro `SpecificRecord` as the primary topic |
| Serialization | `KafkaAvroSerializer` |

`OrderEventPublisher` routes to the DLQ via `OrderTopicRouter.dlqTopic()` when the primary `send()` completes exceptionally. A `CRITICAL` log entry is written if the DLQ write also fails.

---

### State Stores

State stores are internal to the application; external systems do not access them.

| Store | Constant | Type | Key | Value |
|---|---|---|---|---|
| Items store | `Schema.Stores.ITEMS_STORE` (`example-app.items.store`) | Not yet wired to a processor | — | — |

The items store constant is declared in `Schema.Stores` as a placeholder for future Kafka Streams topology work.

---

### Schema Evolution Guidelines

The Confluent Schema Registry defaults to `BACKWARD` compatibility for value subjects. Under `BACKWARD` compatibility:

| Change | Safe? |
|---|---|
| Add a field with a default | ✅ Yes |
| Remove a field that had a default | ✅ Yes |
| Rename a field | ❌ No — rename is a delete + add |
| Change a field's type | ❌ No |
| Remove a required field (no default) | ❌ No |
| Add a new enum symbol | ✅ Yes (with Avro `FULL` mode; check registry config) |

To add a backward-compatible field to `Order.avsc`:

1. Add the field with a `"default"` value in `avro-assets/src/main/avro/Order.avsc`.
2. Run `./gradlew :avro-assets:build` to regenerate the Java class.
3. The registry will accept the new schema version because old consumers can read new messages (they see the default for the unknown field).
