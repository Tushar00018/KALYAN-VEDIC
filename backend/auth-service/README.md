# Auth Service Module (`auth-service`)

Authentication, registration, profile management, and admin user administration microservice (`port: 8080`, MongoDB `user` collection).

## Responsibilities & Security Improvements
- **Mass-Assignment Prevention**: `/session/register` uses `RegisterRequest` DTO and explicitly rejects `UserType.ADMIN` (`403 Forbidden`), forcing initial status to `ACTIVE` and hashing passwords with `BCryptPasswordEncoder`.
- **No Credential Leakage**: User responses use `UserResponse` / `UserDto` (password hashes are never serialized).
- **RBAC & BOLA Enforcement (`RequestIdentityResolver`)**:
  - `GET /session/me`, `PATCH /session/me`, `PATCH /session/change-password` require authenticated identity (`X-User-Id` from gateway or fallback JWT cookie).
  - `GET /session/user` (paginated) and `PATCH /session/admin/users/{userId}/status` require `ADMIN` role.
  - `PATCH /session/reset-password` prevents cross-account resets when authenticated.
- **Null-Safe Logout**: Safely clears `access_token` and `refresh_token` cookies even when no cookies are sent.
- **Observability & OpenAPI**: `CorrelationIdFilter` populates MDC `correlationId` & `userId`; Swagger UI available at `/swagger-ui.html`.

## API Endpoints (`/session`)
| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/session/login` | Public | Authenticate & issue HttpOnly JWT cookies |
| `POST` | `/session/register` | Public | Register `USER` or `PROVIDER` |
| `POST` | `/session/logout` | Public | Clear auth cookies |
| `GET` | `/session/me` | Authenticated | Fetch current user profile |
| `PATCH` | `/session/me` | Authenticated | Update allowed profile fields |
| `PATCH` | `/session/change-password` | Authenticated | Change current user's password |
| `PATCH` | `/session/reset-password` | Authenticated / Verified | Reset password verifying old password |
| `GET` | `/session/user` | `ADMIN` | Paginated user listing |
| `PATCH` | `/session/admin/users/{userId}/status` | `ADMIN` | Activate / block / delete user |

## Testing
```bash
cd backend
mvn test -pl auth-service
```
