# API Gateway Module (`api-gateway`)

Reactive Spring Cloud Gateway edge layer for Kalyan Vedic (`port: 9090`).

## Responsibilities
- **JWT Authentication & Seamless Refresh (`JwtAuthFilter`)**:
  - Reads `access_token` / `refresh_token` HttpOnly cookies (or `Authorization: Bearer <token>`).
  - Transparently refreshes expired/missing access tokens using valid `REFRESH` tokens.
  - Strips incoming client-supplied `X-User-Id`, `X-User-Email`, and `X-User-Role` headers to prevent spoofing, then injects verified identity headers downstream.
- **Role-Based Route Security (`GatewaySecurityConfig`)**:
  - Permits public auth endpoints (`/authService/session/login`, `/register`, `/logout`, `/forgot-password/**`), public venue/service discovery `GET` endpoints, and availability checks.
  - Restricts `/authService/session/user/**` and `/authService/session/admin/**` to `ADMIN`.
  - Returns structured `ApiResponse` JSON errors for `401` and `403`.
- **Rate Limiting (`RateLimitingFilter`)**:
  - In-memory token-bucket rate limiter per client IP with tighter limits on auth endpoints (`app.rate-limit.auth-capacity`), returning HTTP `429` with `Retry-After`.
- **Correlation ID & Access Logging (`LoggingFilter`)**:
  - Propagates or generates `X-Correlation-Id` on all requests and responses with latency logging.

## Configuration
Environment variables (optional defaults provided for local dev):
- `CONFIG_SERVER`, `CONFIG_ENABLED`, `CONFIG_FAIL_FAST`
- `SECRET_KEY`, `EXPIRATION_TIME`, `REFRESH_TOKEN_EXPIRATION_TIME`
- `COOKIE_SECURE` (default `false` for local HTTP; set `true` in HTTPS production)
- `COOKIE_SAME_SITE` (default `Lax`; set `None` for cross-origin HTTPS)
- `RATE_LIMIT_ENABLED`, `RATE_LIMIT_GENERAL_CAPACITY`, `RATE_LIMIT_AUTH_CAPACITY`
- `CORS_ALLOWED_ORIGINS`

## Testing
```bash
cd backend
mvn test -pl api-gateway
```
