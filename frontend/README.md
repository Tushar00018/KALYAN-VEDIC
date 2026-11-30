# Kalyan Vedic — Frontend Web Application

React 19 + TypeScript + Vite 7 frontend for the Kalyan Vedic convention hall booking and event management platform.

## Architecture Overview
- **Strict TypeScript (`src/types/api.ts`, `src/typing/*.ts`)**: Separated API DTOs, request payloads, and UI form contracts with zero `any`.
- **Centralized API Layer (`src/utils/ApiClient.ts`, `src/services/*`)**:
  - Normalized `ApiError` handling for `401`, `403`, `404`, `409` (slot conflict), `422`, `429`, `500`, `503`.
  - Automatic `X-Correlation-Id` tracing header and `Idempotency-Key` support on booking/payment mutations.
  - AbortController signal support via TanStack Query.
- **State Separation**:
  - **Server State**: TanStack Query (`src/queries/*`) with structured query keys and cache invalidation.
  - **Client State**: Redux Toolkit + `redux-persist` (`commonDataReducer` for auth session/theme and `bookingDraftReducer` for Event Builder / checkout state).
- **UI/UX & End-to-End Journeys (`src/pages/*`)**:
  - Public Landing Page (`/`), Advanced Venue & Service Discovery (`/venues`, `/dashboard`), Refresh-Safe Venue Details with Live Hourly Availability Calendar & Reviews (`/service/:id`), 3-Step Idempotent Checkout with 15-min Hold Timer & Failure/Retry Handling (`/checkout`), Booking History & Policy-Based Cancellations (`/bookings`, `/bookings/:id`), Notifications (`/notifications`), Profile & Security (`/profile`), Provider Studio (`/provider/dashboard`), Admin Console (`/admin/dashboard`), FAQ (`/faq`), and Support (`/contact`).

## Scripts
```bash
cd frontend
npm start        # Start Vite dev server on http://localhost:3000
npm run build    # Strict tsc --noEmit + production Vite build
npm test         # Run Vitest + React Testing Library suite
npm run lint     # Run ESLint
```

## Environment Variables
- `VITE_API_BASE_URL` (e.g. `http://localhost:9090/` in `.env.development`)
