# Kalyan Vedic — Backend Microservices

Production-grade Spring Boot 3.5.8 / Java 21 / Spring Cloud 2025.0.0 microservices backend for the Kalyan Vedic convention hall booking and event management platform.

## Module Architecture & Documentation
Each module maintains its own dedicated `README.md`:
- [`common-module`](./common-module/README.md): Shared DTOs (`ApiResponse`, `PagedResponse`, `ErrorResponse`), HTTP-aware exceptions, `JwtUtil`, and Kafka `BookingEvent` contracts.
- [`api-gateway`](./api-gateway/README.md): Reactive Spring Cloud Gateway (`:9090`) with JWT validation/transparent refresh, spoof-proof identity header propagation, IP token-bucket rate limiting, CORS, and correlation IDs.
- [`auth-service`](./auth-service/README.md): Registration, login, profile management, and admin user status controls (`:8080`, MongoDB).
- [`service-management`](./service-management/README.md): Convention halls & event services catalog, paginated discovery, Elasticsearch search, Cloudinary media uploads, Redis caching with graceful degradation, and reviews (`:4040`, MongoDB + Elastic + Redis + Kafka).
- [`booking-service`](./booking-service/README.md): ACID booking engine with hourly slot locking, idempotency keys, Razorpay Test Mode & free Sandbox payment strategy, policy-based refunds, expiration scheduler, and Kafka Transactional Outbox (`:7070`, PostgreSQL + HikariCP).
- [`notification-service`](./notification-service/README.md): Idempotent Kafka consumer (`booking-events`) and user notification feed (`:6060`, MongoDB).
- `config-service` (`:5050`) & `eureka-service` (`:8761`): Centralized config server and Eureka service registry.
- `monitoring/`: Prometheus, Alertmanager, and Grafana dashboards.

## Environment Setup
1. Copy `backend/.env.example` to `backend/.env` and configure secrets/hosts.
2. Never commit `.env` with live credentials to version control.

## Running All Backend Tests
```bash
cd backend
mvn test
```
