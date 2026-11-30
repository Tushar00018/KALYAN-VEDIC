# Notification Service Module (`notification-service`)

Idempotent Kafka event consumer and in-app notification REST service (`port: 6060`, MongoDB `notifications` collection).

## Features
- **Idempotent Kafka Consumer (`BookingEventConsumer`)**: Listens to `booking-events` topic (`Constants.BOOKING_EVENTS_TOPIC`) with manual offset acknowledgment and deduplicates by `eventId` (`@Indexed(unique = true)`).
- **Lifecycle Notifications**: Generates user-readable notifications for `BOOKING_CREATED`, `BOOKING_CONFIRMED`, `PAYMENT_FAILED`, `BOOKING_CANCELLED`, `BOOKING_EXPIRED`, and `REFUND_PROCESSED`.
- **BOLA-Protected REST APIs (`/api/v1/notifications`)**:
  - `GET /api/v1/notifications`: Paginated notification feed for authenticated user.
  - `GET /api/v1/notifications/unread-count`: Unread badge count.
  - `PATCH /api/v1/notifications/{notificationId}/read`: Mark single notification read (enforces ownership).
  - `PATCH /api/v1/notifications/read-all`: Mark all notifications read.

## Testing
```bash
cd backend
mvn test -pl notification-service
```
