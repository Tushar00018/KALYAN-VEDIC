-- ==============================================================================
-- Kalyan Vedic - PostgreSQL Verification Queries
-- Run:
--   psql -h localhost -p 5432 -U postgres -d kalyan_vedic_bookings -f backend/migrations/verify/verify_postgres.sql
-- ==============================================================================

\echo '=== 1. Table Row Counts ==='
SELECT 'hall_day_schedules' AS table_name, COUNT(*) AS row_count FROM hall_day_schedules
UNION ALL
SELECT 'bookings', COUNT(*) FROM bookings
UNION ALL
SELECT 'booking_slots', COUNT(*) FROM booking_slots
UNION ALL
SELECT 'booking_addons', COUNT(*) FROM booking_addons
UNION ALL
SELECT 'payments', COUNT(*) FROM payments
UNION ALL
SELECT 'refunds', COUNT(*) FROM refunds
UNION ALL
SELECT 'outbox_events', COUNT(*) FROM outbox_events
UNION ALL
SELECT 'TOTAL_POSTGRES_ROWS',
       (SELECT COUNT(*) FROM hall_day_schedules) +
       (SELECT COUNT(*) FROM bookings) +
       (SELECT COUNT(*) FROM booking_slots) +
       (SELECT COUNT(*) FROM booking_addons) +
       (SELECT COUNT(*) FROM payments) +
       (SELECT COUNT(*) FROM refunds) +
       (SELECT COUNT(*) FROM outbox_events);

\echo '=== 2. Booking Status Distribution ==='
SELECT status, COUNT(*) AS count, ROUND(COUNT(*) * 100.0 / NULLIF(SUM(COUNT(*)) OVER (), 0), 2) AS pct
FROM bookings
GROUP BY status
ORDER BY count DESC;

\echo '=== 3. Event Type Distribution ==='
SELECT event_type, COUNT(*) AS count
FROM bookings
GROUP BY event_type
ORDER BY count DESC;

\echo '=== 4. Payment Status & Provider Distribution ==='
SELECT gateway_provider, status, COUNT(*) AS count
FROM payments
GROUP BY gateway_provider, status
ORDER BY count DESC;

\echo '=== 5. Outbox Status Distribution ==='
SELECT status, event_type, COUNT(*) AS count
FROM outbox_events
GROUP BY status, event_type
ORDER BY count DESC;

\echo '=== 6. Referential Integrity & Invariant Checks (All Error Counts MUST Be 0) ==='
SELECT 'orphaned_booking_slots' AS check_name, COUNT(*) AS violation_count
FROM booking_slots s
LEFT JOIN bookings b ON s.booking_id = b.id
WHERE b.id IS NULL
UNION ALL
SELECT 'bookings_missing_slot', COUNT(*)
FROM bookings b
LEFT JOIN booking_slots s ON b.id = s.booking_id
WHERE s.id IS NULL
UNION ALL
SELECT 'bookings_missing_schedule_anchor', COUNT(*)
FROM bookings b
LEFT JOIN hall_day_schedules h ON h.hall_id = b.hall_id AND h.event_date = b.event_date
WHERE h.id IS NULL
UNION ALL
SELECT 'orphaned_payments', COUNT(*)
FROM payments p
LEFT JOIN bookings b ON p.booking_id = b.id
WHERE b.id IS NULL
UNION ALL
SELECT 'orphaned_refunds', COUNT(*)
FROM refunds r
LEFT JOIN bookings b ON r.booking_id = b.id
LEFT JOIN payments p ON r.payment_id = p.id
WHERE b.id IS NULL OR p.id IS NULL
UNION ALL
SELECT 'invalid_pricing_math', COUNT(*)
FROM bookings
WHERE ABS((base_hall_amount + addons_amount + tax_amount) - total_amount) > 0.02
UNION ALL
SELECT 'overlapping_active_slots', COUNT(*)
FROM booking_slots s1
JOIN booking_slots s2
  ON s1.hall_id = s2.hall_id
 AND s1.event_date = s2.event_date
 AND s1.id < s2.id
 AND s1.start_time < s2.end_time
 AND s1.end_time > s2.start_time
WHERE s1.status IN ('BOOKED', 'HELD')
  AND s2.status IN ('BOOKED', 'HELD')
UNION ALL
SELECT 'null_mandatory_booking_fields', COUNT(*)
FROM bookings
WHERE booking_reference IS NULL OR user_id IS NULL OR hall_id IS NULL
   OR status IS NULL OR idempotency_key IS NULL OR total_amount IS NULL;
