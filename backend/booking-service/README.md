# Booking Service Module (`booking-service`)

Transactional convention hall booking, hourly time-slot locking, idempotent payment verification, cancellation/refunds, and Kafka outbox publisher (`port: 7070`, PostgreSQL + HikariCP).

## Architecture & Engineering Highlights
- **PostgreSQL ACID Persistence**: `bookings`, `booking_addons`, `booking_slots`, `hall_day_schedules`, `payments`, `refunds`, and `outbox_events` with tuned HikariCP pooling.
- **Double-Booking & Phantom-Read Prevention (`HallScheduleLockService`)**: Acquires a `PESSIMISTIC_WRITE` row lock on `(hallId, eventDate)` in `hall_day_schedules` before evaluating overlapping `[startTime, endTime)` intervals in `booking_slots`, guaranteeing that concurrent overlapping booking attempts never collide.
- **State Machine (`BookingStateMachine`)**: Strictly validates transitions (`PENDING_PAYMENT` -> `CONFIRMED` / `PAYMENT_FAILED` / `EXPIRED` / `CANCELLED`, `CONFIRMED` -> `CANCELLED` -> `REFUNDED`).
- **Idempotency**:
  - `POST /api/v1/bookings` requires `Idempotency-Key` header and safely replays the existing booking + payment order on duplicate retries.
  - `POST /api/v1/payments/verify` is idempotent on already-confirmed bookings.
- **Pluggable Free-Tier Payment Gateway (`PaymentGatewayStrategy`)**:
  - `RazorpayPaymentGateway` (supports free Razorpay Test Mode keys via `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` with bounded timeouts and HMAC-SHA256 verification).
  - `SandboxPaymentGateway` (zero-cost built-in fallback when Razorpay keys are not set).
- **Transactional Outbox & Expiration Schedulers (`BookingSchedulers`)**:
  - Releases expired `PENDING_PAYMENT` holds every 60s.
  - Publishes `PENDING` `OutboxEvent` records reliably to Kafka topic `booking-events`.
- **Policy-Based Refunds**: >= 72h before event: 100% refund; 24h–72h: 50% refund; <24h: 0%.

## Configuration
- `BOOKING_DB_URL` (default `jdbc:postgresql://localhost:5432/kalyan_vedic_bookings`), `BOOKING_DB_USER`, `BOOKING_DB_PASSWORD`
- `PAYMENT_PROVIDER` (`SANDBOX` or `RAZORPAY`), `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`
- `KAFKA_BOOTSTRAP_SERVERS`, `BOOKING_HOLD_TTL_MINUTES`, `BOOKING_TAX_RATE`

## Testing
Runs unit, MockMvc, state-machine, idempotency, and multi-threaded concurrency tests using H2 in PostgreSQL compatibility mode:
```bash
cd backend
mvn test -pl booking-service
```
