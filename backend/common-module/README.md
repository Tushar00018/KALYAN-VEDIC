# Common Module (`common-module`)

Shared domain contracts, security utilities, exception hierarchy, and response envelopes used across Kalyan Vedic backend microservices.

## Overview & Responsibilities
- **Unified API Envelopes**: `ApiResponse<T>`, `ErrorResponse`, and `PagedResponse<T>` for standardized REST responses across all services.
- **HTTP-Aware Exception Hierarchy**:
  - `BusinessException` (configurable HTTP status, default `400`)
  - `ResourceNotFoundException` (`404`)
  - `ConflictException` (`409`)
  - `UnauthorizedException` (`401`)
  - `ForbiddenException` (`403`)
- **JWT Utilities (`JwtUtil`)**:
  - Generates `ACCESS` and `REFRESH` tokens with unique `jti` and `tokenType` claims.
  - Supports `parseClaimsAllowExpired` for safe gateway refresh workflows when an access token expires while its signature remains valid.
- **Cross-Service Event Contracts**:
  - `BookingEvent` & `BookingEventType` shared between `booking-service` and `notification-service` via Kafka (`booking-events` topic).
- **Gateway & Tracing Header Constants (`Constants`)**:
  - `X-Correlation-Id`, `X-User-Id`, `X-User-Email`, `X-User-Role`, `Idempotency-Key`.

## Recent Changes
- Updated root `backend/pom.xml` compiler configuration from Java 8 to Java 21 (`<release>21</release>`).
- Added `PagedResponse<T>`, typed HTTP exceptions, `BookingEvent` contracts, and `JwtUtil` token-type/expired-claim helpers.
- Added unit tests in `JwtUtilTest`.

## Build & Test
```bash
cd backend
mvn test -pl common-module
```
