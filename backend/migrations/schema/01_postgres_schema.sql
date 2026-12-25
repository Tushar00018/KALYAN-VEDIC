-- ==============================================================================
-- Kalyan Vedic - PostgreSQL Schema Migration for Booking Service
-- Database: kalyan_vedic_bookings
-- Matches JPA Entities: HallDaySchedule, Booking, BookingSlot, BookingAddonItem,
--                       Payment, Refund, OutboxEvent
-- Compatible with PostgreSQL 14+ / 16+ / 18+
-- ==============================================================================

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
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_booking_time_order CHECK (end_time > start_time),
    CONSTRAINT chk_booking_guest_count CHECK (guest_count > 0),
    CONSTRAINT chk_booking_amounts CHECK (
        base_hall_amount >= 0 AND addons_amount >= 0 AND tax_amount >= 0 AND total_amount >= 0
    )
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
    version BIGINT DEFAULT 0,
    CONSTRAINT chk_slot_time_order CHECK (end_time > start_time),
    CONSTRAINT chk_slot_status CHECK (status IN ('HELD', 'BOOKED', 'RELEASED'))
);

CREATE TABLE IF NOT EXISTS booking_addons (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    service_id VARCHAR(64) NOT NULL,
    service_name VARCHAR(150) NOT NULL,
    service_type VARCHAR(50),
    quantity INT NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL,
    CONSTRAINT chk_addon_qty CHECK (quantity > 0)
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
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    failure_reason VARCHAR(500),
    version BIGINT DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_payment_status CHECK (status IN ('CREATED', 'AUTHORIZED', 'CAPTURED', 'FAILED'))
);

CREATE TABLE IF NOT EXISTS refunds (
    id VARCHAR(36) PRIMARY KEY,
    booking_id VARCHAR(36) NOT NULL,
    payment_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    gateway_refund_id VARCHAR(120),
    amount NUMERIC(12, 2) NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(24) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_refund_status CHECK (status IN ('PENDING', 'PROCESSED', 'FAILED'))
);

CREATE TABLE IF NOT EXISTS outbox_events (
    id VARCHAR(36) PRIMARY KEY,
    aggregate_type VARCHAR(40) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);
