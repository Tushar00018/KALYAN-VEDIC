-- ==============================================================================
-- Kalyan Vedic - PostgreSQL Secondary Indexes Migration
-- Separated from schema DDL so bulk COPY operations can optionally defer
-- secondary index creation and execute ANALYZE afterward.
-- ==============================================================================

CREATE INDEX IF NOT EXISTS idx_booking_user_created ON bookings(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_booking_hall_date ON bookings(hall_id, event_date DESC, start_time ASC);
CREATE INDEX IF NOT EXISTS idx_booking_status_expires ON bookings(status, expires_at);

CREATE INDEX IF NOT EXISTS idx_slot_hall_date_status ON booking_slots(hall_id, event_date, status);

CREATE INDEX IF NOT EXISTS idx_addon_booking ON booking_addons(booking_id);
CREATE INDEX IF NOT EXISTS idx_addon_service ON booking_addons(service_id);

CREATE INDEX IF NOT EXISTS idx_payment_booking ON payments(booking_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payment_gateway_order ON payments(gateway_order_id);

CREATE INDEX IF NOT EXISTS idx_refund_booking ON refunds(booking_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_outbox_status_created ON outbox_events(status, created_at ASC);

ANALYZE hall_day_schedules;
ANALYZE bookings;
ANALYZE booking_slots;
ANALYZE booking_addons;
ANALYZE payments;
ANALYZE refunds;
ANALYZE outbox_events;
