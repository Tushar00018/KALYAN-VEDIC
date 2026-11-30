-- ==============================================================================
-- Kalyan Vedic - PostgreSQL Schema & Seed Migration for Booking Service
-- Database: kalyan_vedic_bookings
-- Compatible with PostgreSQL 14+ / 16+
-- ==============================================================================

-- Create Tables
CREATE TABLE IF NOT EXISTS hall_day_schedules (
    id VARCHAR(128) PRIMARY KEY,
    hall_id VARCHAR(64) NOT NULL,
    event_date DATE NOT NULL,
    CONSTRAINT uk_hall_day UNIQUE (hall_id, event_date)
);

CREATE TABLE IF NOT EXISTS bookings (
    id VARCHAR(36) PRIMARY KEY,
    booking_reference VARCHAR(32) NOT NULL UNIQUE,
    user_id VARCHAR(64) NOT NULL,
    user_email VARCHAR(150),
    user_name VARCHAR(120),
    hall_id VARCHAR(64) NOT NULL,
    hall_name VARCHAR(150) NOT NULL,
    hall_address VARCHAR(300),
    event_type VARCHAR(40) NOT NULL,
    event_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    guest_count INT NOT NULL,
    status VARCHAR(32) NOT NULL,
    base_hall_amount NUMERIC(12, 2) NOT NULL,
    addons_amount NUMERIC(12, 2) NOT NULL,
    tax_amount NUMERIC(12, 2) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    contact_name VARCHAR(120) NOT NULL,
    contact_phone VARCHAR(20) NOT NULL,
    contact_email VARCHAR(150) NOT NULL,
    notes VARCHAR(500),
    cancellation_reason VARCHAR(500),
    cancelled_at TIMESTAMP WITH TIME ZONE,
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS booking_slots (
    id VARCHAR(36) PRIMARY KEY,
    hall_id VARCHAR(64) NOT NULL,
    event_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    booking_id VARCHAR(36) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    version BIGINT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS booking_addons (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    service_id VARCHAR(64) NOT NULL,
    service_name VARCHAR(150) NOT NULL,
    service_type VARCHAR(50),
    quantity INT NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS payments (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    gateway_provider VARCHAR(24) NOT NULL,
    gateway_order_id VARCHAR(120) NOT NULL UNIQUE,
    gateway_payment_id VARCHAR(120),
    gateway_signature VARCHAR(256),
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    status VARCHAR(24) NOT NULL,
    failure_reason VARCHAR(300),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS refunds (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL,
    payment_id VARCHAR(36) NOT NULL,
    gateway_refund_id VARCHAR(120),
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    status VARCHAR(24) NOT NULL,
    reason VARCHAR(300),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS outbox_events (
    id VARCHAR(36) PRIMARY KEY,
    aggregate_type VARCHAR(40) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    topic VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    retry_count INT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_booking_user_created ON bookings(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_booking_hall_date ON bookings(hall_id, event_date);
CREATE INDEX IF NOT EXISTS idx_booking_status_expires ON bookings(status, expires_at);
CREATE INDEX IF NOT EXISTS idx_slot_hall_date_status ON booking_slots(hall_id, event_date, status);
CREATE INDEX IF NOT EXISTS idx_payment_booking ON payments(booking_id);
CREATE INDEX IF NOT EXISTS idx_payment_gateway_order ON payments(gateway_order_id);

-- ==============================================================================
-- Initial Seed Data: Schedule locks, Sample Bookings, Slots, Addons, Payments
-- ==============================================================================

-- 1. Schedule Lock Anchors
INSERT INTO hall_day_schedules (id, hall_id, event_date) VALUES
('hall-grand-palace-01::2026-12-15', 'hall-grand-palace-01', '2026-12-15'),
('hall-sanskrit-mandapam-02::2026-12-18', 'hall-sanskrit-mandapam-02', '2026-12-18'),
('hall-vedic-heritage-03::2026-12-20', 'hall-vedic-heritage-03', '2026-12-20')
ON CONFLICT (id) DO NOTHING;

-- 2. Confirmed Booking 1 (Vedic Wedding with Catering & Decor Add-ons)
INSERT INTO bookings (
    id, booking_reference, user_id, user_email, user_name,
    hall_id, hall_name, hall_address,
    event_type, event_date, start_time, end_time, guest_count,
    status, base_hall_amount, addons_amount, tax_amount, total_amount, currency,
    idempotency_key, expires_at,
    contact_name, contact_phone, contact_email, notes,
    version, created_at, updated_at
) VALUES (
    'bkg-1001-sample', 'KV-202612-8921', 'usr-test-user-01', 'ramesh.user@kalyanvedic.com', 'Ramesh Sharma',
    'hall-grand-palace-01', 'Grand Vedic Palace & Mandapam', '124 Bannerghatta Main Road, JP Nagar, Bengaluru',
    'WEDDING', '2026-12-15', '09:00:00', '15:00:00', 450,
    'CONFIRMED', 48000.00, 19500.00, 12150.00, 79650.00, 'INR',
    'idem-seed-booking-1001', NOW() + INTERVAL '30 days',
    'Ramesh Sharma', '+919876543210', 'ramesh.user@kalyanvedic.com', 'Traditional Vedic wedding setup with sacred fire pit mandapam.',
    0, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'
) ON CONFLICT (id) DO NOTHING;

-- 3. Confirmed Booking 2 (Naming Ceremony)
INSERT INTO bookings (
    id, booking_reference, user_id, user_email, user_name,
    hall_id, hall_name, hall_address,
    event_type, event_date, start_time, end_time, guest_count,
    status, base_hall_amount, addons_amount, tax_amount, total_amount, currency,
    idempotency_key, expires_at,
    contact_name, contact_phone, contact_email, notes,
    version, created_at, updated_at
) VALUES (
    'bkg-1002-sample', 'KV-202612-9412', 'usr-test-user-01', 'ramesh.user@kalyanvedic.com', 'Ramesh Sharma',
    'hall-sanskrit-mandapam-02', 'Sanskriti Heritage Mandapam', '88 Malleshwaram 18th Cross, Bengaluru',
    'NAMING_CEREMONY', '2026-12-18', '10:00:00', '14:00:00', 120,
    'CONFIRMED', 18000.00, 6000.00, 4320.00, 28320.00, 'INR',
    'idem-seed-booking-1002', NOW() + INTERVAL '30 days',
    'Ramesh Sharma', '+919876543210', 'ramesh.user@kalyanvedic.com', 'Cradle ceremony floral arrangement required.',
    0, NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day'
) ON CONFLICT (id) DO NOTHING;

-- 4. Active Slot Records
INSERT INTO booking_slots (id, hall_id, event_date, start_time, end_time, booking_id, status, expires_at, version)
VALUES
('slot-1001-sample', 'hall-grand-palace-01', '2026-12-15', '09:00:00', '15:00:00', 'bkg-1001-sample', 'CONFIRMED', NOW() + INTERVAL '30 days', 0),
('slot-1002-sample', 'hall-sanskrit-mandapam-02', '2026-12-18', '10:00:00', '14:00:00', 'bkg-1002-sample', 'CONFIRMED', NOW() + INTERVAL '30 days', 0)
ON CONFLICT (id) DO NOTHING;

-- 5. Booking Add-ons
INSERT INTO booking_addons (id, booking_id, service_id, service_name, service_type, quantity, unit_price, total_price)
VALUES
('addon-1001-a', 'bkg-1001-sample', 'srv-catering-01', 'Traditional South Indian Pure Veg Feast', 'CATERING', 30, 450.00, 13500.00),
('addon-1001-b', 'bkg-1001-sample', 'srv-decor-01', 'Vedic Floral Mandapam & Jasmine Entrance', 'DECORATION', 1, 6000.00, 6000.00),
('addon-1002-a', 'bkg-1002-sample', 'srv-music-01', 'Live Nadaswaram & Classical Carnatic Troupe', 'MUSIC', 1, 6000.00, 6000.00)
ON CONFLICT (id) DO NOTHING;

-- 6. Payments
INSERT INTO payments (
    id, booking_id, user_id, gateway_provider, gateway_order_id, gateway_payment_id, gateway_signature,
    amount, currency, status, failure_reason, created_at, updated_at
) VALUES
('pay-1001-sample', 'bkg-1001-sample', 'usr-test-user-01', 'SANDBOX', 'order_mock_sb_1001', 'pay_mock_sb_1001', 'sig_valid_1001', 79650.00, 'INR', 'CAPTURED', NULL, NOW() - INTERVAL '2 days', NOW() - INTERVAL '2 days'),
('pay-1002-sample', 'bkg-1002-sample', 'usr-test-user-01', 'SANDBOX', 'order_mock_sb_1002', 'pay_mock_sb_1002', 'sig_valid_1002', 28320.00, 'INR', 'CAPTURED', NULL, NOW() - INTERVAL '1 day', NOW() - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;
