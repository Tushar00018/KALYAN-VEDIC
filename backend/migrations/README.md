# Kalyan Vedic - Database Schema, Seed & 1M Load-Test Guide

This directory cleanly separates **small UI smoke seeds**, **versioned schema/index migrations**, **large-scale (~1M+) load-test data generation**, and **post-load verification**:

```
backend/migrations/
├── 01_postgres_seed_bookings.sql          # Initial UI smoke seed (PostgreSQL)
├── 02_mongodb_seed_services_and_users.js  # Initial UI smoke seed (MongoDB)
├── schema/                                # Production-aligned DDL, indexes & ES mappings
│   ├── 01_postgres_schema.sql
│   ├── 02_postgres_indexes.sql
│   ├── 03_mongodb_indexes.js
│   └── 04_elasticsearch_mappings.json
├── verify/                                # Standalone verification scripts
│   ├── verify_postgres.sql
│   ├── verify_mongodb.js
│   └── verify_elasticsearch.ps1
├── data-seeder/                           # Multi-threaded streaming Java 21 bulk loader
│   ├── pom.xml
│   ├── src/main/resources/seeder.properties
│   └── src/main/java/com/kalyanvedic/seeder/...
├── run-load-seed.ps1                      # One-command PowerShell launcher (Windows)
├── run-load-seed.sh                       # One-command Shell launcher (Linux/macOS/WSL)
└── README.md
```

---

## 1. Initial UI Smoke Seed (Small Sample Dataset)

For quick local UI visualization (6 sample venues/services, 3 sample users, 2 bookings):

### PostgreSQL (`kalyan_vedic_bookings`)
```bash
psql -h localhost -p 5432 -U postgres -d kalyan_vedic_bookings -f backend/migrations/01_postgres_seed_bookings.sql
```

### MongoDB (`kalyan-vedic`)
```bash
mongosh mongodb://localhost:27017/kalyan-vedic backend/migrations/02_mongodb_seed_services_and_users.js
```

Test credentials: `ramesh.user@kalyanvedic.com` / `provider@kalyanvedic.com` / `admin@kalyanvedic.com` (Password: `Password@123`).

---

## 2. Large-Scale (~1 Million Record) Load-Test Seeding

### Record Distribution at `--scale 1.0`

| Store | Entity / Table / Index | Volume | Notes |
| :--- | :--- | ---: | :--- |
| **MongoDB** | `user` (`auth-service`) | 50,000 | 50 `ADMIN`, 2,500 `PROVIDER`, 47,450 `USER`; BCrypt `Password@123` |
| **MongoDB** | `resource` (`service-management`) | 10,000 | Curated image galleries (`images[]`) |
| **MongoDB** | `service` (`service-management`) | 10,000 | 5,500 venues (`MINI_HALL`/`MEDIUM_HALL`/`LARGE_HALL`) + 4,500 add-ons; exact `averageRating` & `reviewCount` |
| **MongoDB** | `review` (`service-management`) | 180,000 | Bijectively assigned to services; valid 1–5 ratings & customer refs |
| **MongoDB** | `audit` (`service-management`) | 455,000 | `SERVICE_VIEW` (60%), `CART_VIEW` (15%), `LOGIN` (15%), `LOGOUT` (10%) |
| **MongoDB** | `notifications` (`notification-service`) | 295,000 | Matched 1:1 with booking lifecycle `eventId` & `bookingReference` |
| **MongoDB Subtotal** | | **1,000,000** | |
| **PostgreSQL** | `hall_day_schedules` | ~103,334 | Unique `(hall_id, event_date)` lock anchors |
| **PostgreSQL** | `bookings` | 155,000 | Realistic statuses, valid GST 18% pricing, refs to active users & halls |
| **PostgreSQL** | `booking_slots` | 155,000 | 1:1 with `bookings`; zero overlapping active (`BOOKED`/`HELD`) slots |
| **PostgreSQL** | `booking_addons` | ~140,000 | 0–2 add-ons per booking referencing active add-on services |
| **PostgreSQL** | `payments` | 155,000 | `SANDBOX` & `RAZORPAY`, unique `gateway_order_id` & `idempotency_key` |
| **PostgreSQL** | `refunds` | ~15,500 | Linked to `REFUNDED` & `REFUND_INITIATED` bookings/payments |
| **PostgreSQL** | `outbox_events` | ~303,800 | Valid `BookingEvent` JSON payloads (`PUBLISHED` / `PENDING` / `FAILED`) |
| **PostgreSQL Subtotal** | | **~1,027,600** | |
| **Elasticsearch** | `services` | 10,000 | Synced 1:1 with MongoDB `service` + embedded `resource` & `elasticsearch.json` analyzers |
| **Elasticsearch** | `audit` | 455,000 | Synced 1:1 with MongoDB `audit` (`createdAt`/`updatedAt`) |
| **Elasticsearch Subtotal** | | **465,000** | Automatically skipped cleanly if ES is unreachable/disabled |

---

## 3. How to Execute

> **Prerequisite**: Ensure PostgreSQL (`localhost:5432`, DB `kalyan_vedic_bookings`), MongoDB (`localhost:27017` or `MONGO_URI` in `backend/.env`), and optionally Elasticsearch (`ELASTIC_URI` in `backend/.env`) are running. Connection settings are automatically read from `backend/.env`, OS env vars, and `seeder.properties`.

### Single Command — Full 1M Dataset (Windows PowerShell)
```powershell
.\backend\migrations\run-load-seed.ps1 -Scale 1.0 -Threads 4
```

### Single Command — Full 1M Dataset (Linux / macOS / Git Bash)
```bash
bash backend/migrations/run-load-seed.sh --scale 1.0 --threads 4
```

### Quick Smoke Run (1% = ~10k Mongo + ~10k Postgres)
```powershell
.\backend\migrations\run-load-seed.ps1 -Scale 0.01 -Threads 2
```

### Custom Counts, Batch Sizes, and Targets
```powershell
.\backend\migrations\run-load-seed.ps1 `
  -Targets "postgres,mongo,elastic" `
  -Threads 8 `
  -Seed 20261206 `
  --users 50000 --services 10000 --reviews 180000 --audits 455000 --bookings 155000 --notifications 295000 `
  --batch-mongo 5000 --batch-postgres 25000 --batch-elastic 2500
```

### Restart / Resume Without Re-Cleaning
If an execution is interrupted mid-way, simply re-run without `-Clean`. PostgreSQL uses temp-table `COPY` + `INSERT ... ON CONFLICT DO NOTHING`, MongoDB uses `insertMany(ordered=false)` ignoring duplicate keys (`11000`), and Elasticsearch uses idempotent `_bulk` indexing on deterministic `_id`s.

---

## 4. Cleanup & Regeneration

### Clean Only Load-Test Records (`*-load-*`, `idem-load-%`)
Preserves manually created dev records and initial `01_*` / `02_*` smoke seed records:
```powershell
.\backend\migrations\run-load-seed.ps1 -Scale 1.0 -Clean
```

### Full Database Wipe & Fresh Regeneration (`TRUNCATE_ALL`)
```powershell
.\backend\migrations\run-load-seed.ps1 -Scale 1.0 -CleanAll
```

### Cleanup Only (Zero Insert)
Removes prior `*-load-*` records cleanly without inserting any new records:
```powershell
.\backend\migrations\run-load-seed.ps1 -CleanOnly
```

---

## 5. Verification & Execution Reports

The seeder automatically runs integrity checks after loading and writes:
- `backend/migrations/reports/last_seed_report.md`
- `backend/migrations/reports/last_seed_report.json`

### Re-run Verification Only
```powershell
.\backend\migrations\run-load-seed.ps1 -VerifyOnly
```

### Run Standalone DB Verification Scripts
```bash
# PostgreSQL
psql -h localhost -p 5432 -U postgres -d kalyan_vedic_bookings -f backend/migrations/verify/verify_postgres.sql

# MongoDB
mongosh mongodb://localhost:27017/kalyan-vedic backend/migrations/verify/verify_mongodb.js

# Elasticsearch (PowerShell)
.\backend\migrations\verify\verify_elasticsearch.ps1
```
