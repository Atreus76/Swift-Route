# SwiftRoute — Logistics Management System

A logistics management system built with Java Spring Boot, designed as a learning project to practice **Clean Architecture**, **Domain-Driven Design (DDD)**, and **SOLID principles**.

---

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Language |
| Spring Boot 3.3.x | Application framework |
| MyBatis | Database mapping |
| PostgreSQL | Database |
| Flyway | Database migrations |
| Lombok | Boilerplate reduction |
| Testcontainers | Integration testing |
| JUnit 5 | Unit testing |

---

## Architecture

SwiftRoute is a **modular monolith** with three bounded contexts, each with strict package boundaries and no direct cross-context dependencies.

```
com.example.swiftroute
├── order       → Order Management
├── dispatch    → Dispatch & Routing
├── tracking    → Shipment Tracking
└── shared      → Shared kernel (domain primitives, events, exceptions)
```

Each bounded context follows a layered architecture:

```
infrastructure/
  ├── web/          → REST controllers, request/response DTOs
  └── persistence/  → MyBatis mappers, persistence models, repository adapters
application/
  ├── port/         → Repository and strategy interfaces (output ports)
  └── service/      → Application services (use case orchestration)
domain/
  ├── model/        → Aggregate roots, entities, domain events
  └── valueobject/  → Immutable value objects
```

---

## Bounded Contexts

### Order Management
Handles the full order lifecycle from placement to delivery.

**Key domain concepts:**
- `Order` — aggregate root with state machine protection
- `OrderLine` — owned entity, only created through `Order`
- `DeliveryAddress` — immutable value object embedded in orders
- `OrderStatus` — state machine: `PENDING → CONFIRMED → DISPATCHED → DELIVERED`

**Pricing strategies (Strategy pattern):**
- `WeightBasedPricingStrategy` — base fee + rate per kg
- `ZoneBasedPricingStrategy` — base fee by destination country + rate per kg

Switch strategies via `application.properties`:


---

### Dispatch & Routing
Manages route planning, driver/vehicle assignment, and dispatching.

**Key domain concepts:**
- `Route` — aggregate root, owns the full dispatch lifecycle
- `RouteStop` — owned entity, one delivery stop per order on a route
- `Driver` — independent entity with availability tracking
- `Vehicle` — independent entity with capacity constraints

**Route lifecycle:**
```
PLANNED → ASSIGNED → IN_PROGRESS → COMPLETED
```

---

### Shipment Tracking
Records and exposes the full tracking history for every order.

**Key design decisions:**
- Append-only event log — tracking events are never updated or deleted
- Reacts to domain events from Order and Dispatch contexts via `@EventListener`
- Segregated read/write ports (`TrackingEventReader` / `TrackingEventWriter`)

---

## SOLID Principles Applied

| Principle | Where |
|---|---|
| **Single Responsibility** | Each class has one job — `Order` enforces rules, `OrderRepositoryAdapter` handles persistence, `CapacityConstraintChecker` only checks capacity |
| **Open/Closed** | `PricingStrategy` and `OrderStatus` — add new behavior without modifying existing code |
| **Liskov Substitution** | `WeightBasedPricingStrategy` and `ZoneBasedPricingStrategy` are fully interchangeable |
| **Interface Segregation** | `TrackingEventReader` and `TrackingEventWriter` are separate ports |
| **Dependency Inversion** | Application layer depends on interfaces (ports), never on MyBatis or infrastructure directly |

---

## Cross-Context Communication

Bounded contexts communicate via **domain events** — no direct service-to-service calls.

```
OrderApplicationService
  → fires OrderConfirmedEvent

TrackingService
  → @EventListener(OrderConfirmedEvent)
  → records TrackingEvent

DispatchApplicationService
  → fires RouteDispatchedEvent(routeId, orderIds)

OrderApplicationService
  → @EventListener(RouteDispatchedEvent)
  → marks each order as DISPATCHED
  → fires OrderDispatchedEvent

TrackingService
  → @EventListener(OrderDispatchedEvent)
  → records TrackingEvent
```

---

## Getting Started

### Prerequisites
- Java 21
- Maven
- Docker

### 1. Start PostgreSQL

```bash
docker run -d --name swiftroute-db \
  -e POSTGRES_DB=swiftroute \
  -e POSTGRES_USER=swiftroute \
  -e POSTGRES_PASSWORD=swiftroute \
  -p 5432:5432 \
  postgres:16
```

### 2. Configure `application.properties`

Set the `JWT_SECRET` environment variable to a random text of at least 32 characters. The app does not start without it. Do not commit the real value.

### 3. Run the application

```bash
./mvnw spring-boot:run
```

Flyway will automatically apply all migrations on startup.

### 4. Run tests

```bash
./mvnw test
```

---

## API Reference

21 endpoints, plus a health check. The base URL is `http://localhost:8080`, and all IDs are UUIDs.

### Login

| Method | Endpoint | Description | Body | Success |
|---|---|---|---|---|
| `POST` | `/api/auth/register` | Create a `CUSTOMER` user; returns no token | [Email and password](#email-and-password) | `201` |
| `POST` | `/api/auth/login` | Get a JWT, valid for 24 hours | [Email and password](#email-and-password) | `200` + `{ "token": "..." }` |

These two endpoints are public. Every other endpoint, including the health check, needs the token in a header:

```
Authorization: Bearer <token>
```

### Who can do what

| Action | `CUSTOMER` | `DRIVER` | `DISPATCHER`, `ADMIN` |
|---|---|---|---|
| Place an order | Yes | Yes | Yes |
| Open, cancel, track or add lines to an order | Own orders | Own orders | All orders |
| List orders by status, confirm an order | No | No | Yes |
| Create or open drivers and vehicles | No | No | Yes |
| Open a route, complete a stop | No | Yes | Yes |
| Create, assign, dispatch or complete a route; add stops | No | No | Yes |

Someone else's order returns `404`, so the response does not reveal that it exists.

No endpoint changes a role yet. For local testing, change it in the database:

```sql
UPDATE users SET role = 'DISPATCHER' WHERE email = 'you@example.com';
```

### Orders

| Method | Endpoint | Description | Body | Success |
|---|---|---|---|---|
| `POST` | `/api/orders` | Place a new order | [Place order](#place-order) | `201` + order |
| `GET` | `/api/orders?status=PENDING&page=0&size=20` | List orders by status | – | `200` + page of orders |
| `GET` | `/api/orders/{id}` | Get one order | – | `200` + order |
| `POST` | `/api/orders/{id}/lines` | Add a line; the order must be `PENDING` | [Order line](#order-line) | `200` |
| `POST` | `/api/orders/{id}/confirm` | `PENDING` → `CONFIRMED` | – | `200` |
| `POST` | `/api/orders/{id}/cancel` | Cancel a `PENDING`, `CONFIRMED` or `FAILED` order | – | `200` |

In the list, `status` is required: `PENDING`, `CONFIRMED`, `DISPATCHED`, `DELIVERED`, `CANCELLED` or `FAILED`. `page` starts at 0, and `size` is 1 to 100 (20 if left out).

### Drivers and vehicles

| Method | Endpoint | Description | Body | Success |
|---|---|---|---|---|
| `POST` | `/api/drivers` | Create a driver | [Driver](#driver) | `201` + driver |
| `GET` | `/api/drivers/{id}` | Get one driver | – | `200` + driver |
| `POST` | `/api/vehicles` | Create a vehicle | [Vehicle](#vehicle) | `201` + vehicle |
| `GET` | `/api/vehicles/{id}` | Get one vehicle | – | `200` + vehicle |

### Routes

| Method | Endpoint | Description | Body | Success |
|---|---|---|---|---|
| `POST` | `/api/routes` | Create a route | [Route](#route) | `201` + route |
| `GET` | `/api/routes/{id}` | Get one route and its stops | – | `200` + route |
| `POST` | `/api/routes/{id}/assign` | Assign an available driver and vehicle | [Assign](#assign) | `200` |
| `POST` | `/api/routes/{id}/stops` | Add a `CONFIRMED` order; the route must be `ASSIGNED` | [Stop](#stop) | `200` |
| `POST` | `/api/routes/{id}/dispatch` | Check capacity, then `ASSIGNED` → `IN_PROGRESS` | – | `200` |
| `POST` | `/api/routes/{id}/stops/{stopId}/complete` | Complete a stop; its order becomes `DELIVERED` | – | `200` |
| `POST` | `/api/routes/{id}/complete` | `IN_PROGRESS` → `COMPLETED`; frees the driver and vehicle | – | `200` |

Get the `stopId` from `GET /api/routes/{id}`. Orders change to `DISPATCHED` or `DELIVERED` a few seconds after the request, when the outbox poller runs (every 5 seconds).

### Tracking

| Method | Endpoint | Description | Body | Success |
|---|---|---|---|---|
| `GET` | `/api/tracking/orders/{orderId}` | Get the tracking history of an order | – | `200` + list of events |
| `POST` | `/api/tracking` | **Not implemented:** returns the body and saves nothing | any text | `200` |

### Health

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/actuator/health` | Is the application running? |

### Request bodies

Every field is required.

#### Email and password

```json
{ "email": "you@example.com", "password": "your-password" }
```

#### Place order

```json
{
  "street": "123 Main St",
  "city": "Hanoi",
  "postalCode": "100000",
  "country": "Vietnam"
}
```

The customer ID is not in the body. The app uses the ID of the logged-in user.

#### Order line

```json
{
  "orderId": "same ID as in the URL",
  "sku": "SKU001",
  "description": "Office chair",
  "quantity": 2,
  "weightKg": 50,
  "volumeM3": 0.5,
  "unitPrice": 120.00
}
```

#### Driver

```json
{ "name": "John", "licenseNumber": "ABC123", "phoneNumber": "0901234567" }
```

#### Vehicle

```json
{ "type": "VAN", "licensePlate": "51A-12345", "maxWeightKg": 1000, "maxVolumeM3": 10 }
```

#### Route

```json
{ "plannedDate": "2026-07-24" }
```

#### Assign

```json
{ "driverId": "uuid", "vehicleId": "uuid" }
```

#### Stop

```json
{ "orderId": "uuid", "stopSequence": 1 }
```

### Errors

| Status | When |
|---|---|
| `400` | A required field is missing; the response lists the fields |
| `401` | No token, an invalid or expired token, or a wrong email or password |
| `403` | Logged in, but the role is not allowed to do this |
| `404` | The order, route, driver or vehicle does not exist, or the order belongs to someone else |
| `422` | The action is not allowed in the current status, such as cancelling a delivered order, or the email is already registered |
| `500` | Anything else. For now this includes an invalid ID or status, a zero quantity, an order that is not confirmed, and a vehicle over capacity |

---

## Example Flow

```bash
# 0. Log in as a dispatcher and send the token with every request below
POST /api/auth/login   { "email": "dispatcher@example.com", "password": "..." }

# 1. Create driver and vehicle
POST /api/drivers   { "name": "John", "licenseNumber": "ABC123", "phoneNumber": "0901234567" }
POST /api/vehicles  { "type": "VAN", "licensePlate": "51A-12345", "maxWeightKg": 1000, "maxVolumeM3": 10 }

# 2. Place and confirm an order
POST /api/orders        { "street": "123 Main St", "city": "Hanoi", "postalCode": "100000", "country": "Vietnam" }
POST /api/orders/{id}/lines   { "orderId": "{id}", "sku": "SKU001", "description": "Office chair", "quantity": 2, "weightKg": 50, "volumeM3": 0.5, "unitPrice": 120 }
POST /api/orders/{id}/confirm

# 3. Plan and dispatch a route
POST /api/routes              { "plannedDate": "2026-07-24" }
POST /api/routes/{id}/assign  { "driverId": "uuid", "vehicleId": "uuid" }
POST /api/routes/{id}/stops   { "orderId": "uuid", "stopSequence": 1 }
POST /api/routes/{id}/dispatch

# 4. Complete delivery
GET  /api/routes/{id}                          # copy the stop ID
POST /api/routes/{id}/stops/{stopId}/complete
POST /api/routes/{id}/complete

# 5. Check tracking history
GET /api/tracking/orders/{orderId}
```

---

## Database Schema

```
users           → login accounts and roles
orders          → core order data with embedded delivery address
order_lines     → line items belonging to an order
drivers         → driver registry
vehicles        → vehicle registry
routes          → planned delivery routes
route_stops     → individual delivery stops on a route
tracking_events → append-only delivery event log
```

---

## What to Explore Next

- **`NotificationChannel` implementations** — add `EmailChannel` and `SmsChannel`
- **`RoutingStrategy` second implementation** — `NearestNeighborStrategy` for optimized stop ordering
- **Role management** — let an admin change a user's role
- **Redis caching** — cache frequently read routes and orders
- **Docker Compose** — containerize the full application
- **Outbox pattern** — reliable async event publishing with guaranteed delivery
