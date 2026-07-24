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

### Order Management

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/orders` | Place a new order |
| `GET` | `/api/orders/{id}` | Get order by ID |
| `POST` | `/api/orders/{id}/lines` | Add a line item |
| `POST` | `/api/orders/{id}/confirm` | Confirm order |
| `POST` | `/api/orders/{id}/cancel` | Cancel order |
| `GET` | `/api/orders?status=PENDING&page=0&size=20` | Get orders by status (paginated) |

### Dispatch & Routing

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/drivers` | Create a driver |
| `POST` | `/api/vehicles` | Create a vehicle |
| `POST` | `/api/routes` | Create a route |
| `POST` | `/api/routes/{id}/assign` | Assign driver and vehicle |
| `POST` | `/api/routes/{id}/stops` | Add a delivery stop |
| `POST` | `/api/routes/{id}/dispatch` | Dispatch route |
| `POST` | `/api/routes/{id}/complete` | Complete route |
| `POST` | `/api/routes/{id}/stops/{stopId}/complete` | Complete a stop |

### Shipment Tracking

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/tracking/orders/{orderId}` | Get tracking history for an order |

---

## Example Flow

```bash
# 1. Create driver and vehicle
POST /api/drivers   { "name": "John", "licenseNumber": "ABC123", "phoneNumber": "0901234567" }
POST /api/vehicles  { "type": "VAN", "licensePlate": "51A-12345", "maxWeightKg": 1000, "maxVolumeM3": 10 }

# 2. Place and confirm an order
POST /api/orders        { "customerId": "uuid", "street": "...", "city": "Hanoi", ... }
POST /api/orders/{id}/lines   { "sku": "SKU001", "quantity": 2, "weightKg": 50, ... }
POST /api/orders/{id}/confirm

# 3. Plan and dispatch a route
POST /api/routes              { "plannedDate": "2026-07-24" }
POST /api/routes/{id}/assign  { "driverId": "uuid", "vehicleId": "uuid" }
POST /api/routes/{id}/stops   { "orderId": "uuid", "stopSequence": 1 }
POST /api/routes/{id}/dispatch

# 4. Complete delivery
POST /api/routes/{id}/stops/{stopId}/complete

# 5. Check tracking history
GET /api/tracking/orders/{orderId}
```

---

## Database Schema

```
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
- **Spring Security** — authenticate requests and derive `customerId` from JWT token
- **Redis caching** — cache frequently read routes and orders
- **Docker Compose** — containerize the full application
- **Outbox pattern** — reliable async event publishing with guaranteed delivery
