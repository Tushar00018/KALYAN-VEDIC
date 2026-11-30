# Kalyan Vedic - Database Seed & Migration Guide

This directory contains database migration and initial seed data scripts that match the microservices architecture and entities:

1. **PostgreSQL** (`kalyan_vedic_bookings`): Used by `booking-service` for ACID bookings, schedules, hourly slot locks, payments, and outbox events.
2. **MongoDB** (`kalyan_vedic`): Used by `auth-service` (users), `service-management` (venues, services, resources, reviews), and `notification-service` (notifications).

---

## 1. Quick Setup for the Team

### A. Seed PostgreSQL (`01_postgres_seed_bookings.sql`)

Make sure your PostgreSQL container/instance is running (e.g. from `docker-compose.yml`):

```bash
# Using Docker (from backend root):
docker exec -i postgres-booking psql -U postgres -d kalyan_vedic_bookings < migrations/01_postgres_seed_bookings.sql

# Or using local psql:
psql -h localhost -p 5432 -U postgres -d kalyan_vedic_bookings -f migrations/01_postgres_seed_bookings.sql
```

#### What gets populated:
- **Lock Anchors (`hall_day_schedules`)**: Prevents phantom read race conditions.
- **Bookings (`bookings`)**:
  - `KV-202612-8921`: Confirmed Wedding at *Grand Vedic Palace* with catering and floral decor add-ons.
  - `KV-202612-9412`: Confirmed Naming Ceremony at *Sanskriti Heritage Mandapam*.
- **Slots (`booking_slots`)**: Pre-reserved slots for conflict detection.
- **Add-on Services (`booking_addons`)**: Catering, Decor, Live Nadaswaram troupe.
- **Payments (`payments`)**: Captured sandbox transactions.

---

### B. Seed MongoDB (`02_mongodb_seed_services_and_users.js`)

Run against your MongoDB instance:

```bash
# Using mongosh:
mongosh mongodb://localhost:27017/kalyan_vedic migrations/02_mongodb_seed_services_and_users.js

# If using Docker:
docker exec -i <mongo_container_name> mongosh mongodb://localhost:27017/kalyan_vedic < migrations/02_mongodb_seed_services_and_users.js
```

#### What gets populated:
- **Users (`user` collection)**:
  - **User**: `ramesh.user@kalyanvedic.com` | Password: `Password@123` (Pre-linked to sample bookings)
  - **Provider**: `provider@kalyanvedic.com` | Password: `Password@123` (Owner of the venues & services)
  - **Admin**: `admin@kalyanvedic.com` | Password: `Password@123`
- **Venues (`service` collection)**:
  - *Grand Vedic Palace & Mandapam* (Large Hall, 200–1200 cap, ₹8,000/hr, Bengaluru)
  - *Sanskriti Heritage Mandapam* (Medium Hall, 80–450 cap, ₹4,500/hr, Bengaluru)
  - *Vedic Heritage Mini Kalyana Bhavan* (Mini Hall, 30–150 cap, ₹2,500/hr, Bengaluru)
- **Add-on Services (`service` collection)**:
  - *Traditional South Indian Pure Veg Feast* (Catering, ₹450/plate)
  - *Vedic Floral Mandapam & Jasmine Entrance* (Decor, ₹6,000 flat)
  - *Live Nadaswaram & Classical Carnatic Troupe* (Music, ₹6,000/event)
- **High-Resolution Gallery Resources (`resource` collection)**: Curated Unsplash CDN venue and event pictures.
- **Customer Reviews (`review` collection)**: 5-star verified customer feedback.
- **Notifications (`notifications` collection)**: Sample unread and read booking notifications.

---

## 2. Visualizing on the Frontend UI

Once seeded and the services are running:

1. **Landing Page (`http://localhost:5173/`)**:
   - Featured halls, services, and categories render with full imagery, price tags, and ratings.
2. **Discovery Page (`http://localhost:5173/venues`)**:
   - Test filters: Category (`VENUE`, `FOOD`, `DECOR`, `MEDIA`), Hall types (`LARGE_HALL`, `MEDIUM_HALL`, `MINI_HALL`), city (`Bengaluru`), and price range.
3. **Venue Details (`/service/view?id=hall-grand-palace-01`)**:
   - High-res image gallery, facilities list, hourly price breakdown, customer reviews, and interactive hourly slot selector.
4. **My Bookings (`http://localhost:5173/bookings`)**:
   - Log in as `ramesh.user@kalyanvedic.com` (`Password@123`) to view confirmed reservations (`KV-202612-8921`), price breakdowns (Base + Addons + 18% GST), and cancellation actions.
5. **Notifications (`http://localhost:5173/notifications`)**:
   - View booking confirmation alerts and payment receipt badges.
