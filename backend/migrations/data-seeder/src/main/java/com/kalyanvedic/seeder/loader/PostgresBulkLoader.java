package com.kalyanvedic.seeder.loader;

import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory.*;
import com.kalyanvedic.seeder.model.SeedPlan;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.postgresql.PGConnection;
import org.postgresql.copy.CopyManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * High-throughput streaming PostgreSQL bulk loader backed by HikariCP and {@link CopyManager}.
 * Streams batches into transaction-scoped TEMP tables via COPY CSV and merges via
 * ON CONFLICT DO NOTHING so execution is fast, memory-bounded, and safely restartable.
 */
public class PostgresBulkLoader implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(PostgresBulkLoader.class);

    private static final List<String> SECONDARY_INDEX_NAMES = List.of(
            "idx_booking_user_created",
            "idx_booking_hall_date",
            "idx_booking_status_expires",
            "idx_slot_hall_date_status",
            "idx_addon_booking",
            "idx_addon_service",
            "idx_payment_booking",
            "idx_payment_gateway_order",
            "idx_refund_booking",
            "idx_outbox_status_created"
    );

    private static final List<String> SECONDARY_INDEX_DDL = List.of(
            "CREATE INDEX IF NOT EXISTS idx_booking_user_created ON bookings(user_id, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_booking_hall_date ON bookings(hall_id, event_date DESC, start_time ASC)",
            "CREATE INDEX IF NOT EXISTS idx_booking_status_expires ON bookings(status, expires_at)",
            "CREATE INDEX IF NOT EXISTS idx_slot_hall_date_status ON booking_slots(hall_id, event_date, status)",
            "CREATE INDEX IF NOT EXISTS idx_addon_booking ON booking_addons(booking_id)",
            "CREATE INDEX IF NOT EXISTS idx_addon_service ON booking_addons(service_id)",
            "CREATE INDEX IF NOT EXISTS idx_payment_booking ON payments(booking_id, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_payment_gateway_order ON payments(gateway_order_id)",
            "CREATE INDEX IF NOT EXISTS idx_refund_booking ON refunds(booking_id, created_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_outbox_status_created ON outbox_events(status, created_at ASC)"
    );

    private final SeederConfig config;
    private final HikariDataSource dataSource;

    public PostgresBulkLoader(SeederConfig config) {
        this.config = config;
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.getPostgresUrl());
        hc.setUsername(config.getPostgresUser());
        hc.setPassword(config.getPostgresPassword());
        hc.setPoolName("SeederPostgresPool");
        hc.setMaximumPoolSize(Math.max(4, config.getThreads() + 2));
        hc.setMinimumIdle(2);
        hc.setConnectionTimeout(10_000);
        hc.addDataSourceProperty("reWriteBatchedInserts", "true");
        this.dataSource = new HikariDataSource(hc);
    }

    public Map<String, Long> loadAll(SeedPlan plan, DeterministicEntityFactory factory) throws Exception {
        long t0 = System.currentTimeMillis();
        ensureSchema();

        if (config.isCleanBeforeSeed()) {
            cleanupPreviousSeed();
        }

        if (config.isDeferIndexes()) {
            dropSecondaryIndexes();
        }

        AtomicLong schedulesInserted = new AtomicLong();
        AtomicLong bookingsInserted = new AtomicLong();
        AtomicLong slotsInserted = new AtomicLong();
        AtomicLong addonsInserted = new AtomicLong();
        AtomicLong paymentsInserted = new AtomicLong();
        AtomicLong refundsInserted = new AtomicLong();
        AtomicLong outboxInserted = new AtomicLong();

        int totalSchedules = plan.scheduleCount();
        if (totalSchedules > 0) {
            // Convert target row batch size into schedule batch size (~1.5 bookings per schedule)
            int schedulesPerBatch = Math.max(500, config.getPostgresBatchSize() / 2);
            int workers = Math.min(config.getThreads(), Math.max(1, (totalSchedules + schedulesPerBatch - 1) / schedulesPerBatch));

            log.info("PostgreSQL: Loading {} schedules (~{} bookings) using {} worker threads, batch={} schedules",
                    totalSchedules, plan.bookingCount(), workers, schedulesPerBatch);

            ExecutorService pool = Executors.newFixedThreadPool(workers);
            try {
                List<Future<?>> futures = new ArrayList<>();
                for (int w = 0; w < workers; w++) {
                    final int workerId = w;
                    futures.add(pool.submit(() -> {
                        int rangeStart = (int) (((long) totalSchedules * workerId) / workers);
                        int rangeEnd = (int) (((long) totalSchedules * (workerId + 1)) / workers);
                        processScheduleRange(
                                rangeStart, rangeEnd, schedulesPerBatch, factory,
                                schedulesInserted, bookingsInserted, slotsInserted,
                                addonsInserted, paymentsInserted, refundsInserted, outboxInserted
                        );
                        return null;
                    }));
                }
                for (Future<?> f : futures) {
                    f.get();
                }
            } finally {
                pool.shutdownNow();
            }
        }

        if (config.isDeferIndexes()) {
            recreateSecondaryIndexesAndAnalyze();
        } else {
            analyzeAllTables();
        }

        long elapsed = System.currentTimeMillis() - t0;
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("hall_day_schedules", schedulesInserted.get());
        stats.put("bookings", bookingsInserted.get());
        stats.put("booking_slots", slotsInserted.get());
        stats.put("booking_addons", addonsInserted.get());
        stats.put("payments", paymentsInserted.get());
        stats.put("refunds", refundsInserted.get());
        stats.put("outbox_events", outboxInserted.get());
        long total = stats.values().stream().mapToLong(Long::longValue).sum();
        log.info("PostgreSQL bulk load completed in {} ms ({} total rows merged: {})", elapsed, total, stats);
        return stats;
    }

    private void processScheduleRange(
            int start,
            int end,
            int batchSize,
            DeterministicEntityFactory factory,
            AtomicLong schedulesInserted,
            AtomicLong bookingsInserted,
            AtomicLong slotsInserted,
            AtomicLong addonsInserted,
            AtomicLong paymentsInserted,
            AtomicLong refundsInserted,
            AtomicLong outboxInserted
    ) throws Exception {
        StringBuilder sbSched = new StringBuilder(64 * 1024);
        StringBuilder sbBooking = new StringBuilder(512 * 1024);
        StringBuilder sbSlot = new StringBuilder(128 * 1024);
        StringBuilder sbAddon = new StringBuilder(128 * 1024);
        StringBuilder sbPay = new StringBuilder(256 * 1024);
        StringBuilder sbRefund = new StringBuilder(32 * 1024);
        StringBuilder sbOutbox = new StringBuilder(512 * 1024);

        for (int cursor = start; cursor < end; cursor += batchSize) {
            int batchEnd = Math.min(end, cursor + batchSize);
            sbSched.setLength(0);
            sbBooking.setLength(0);
            sbSlot.setLength(0);
            sbAddon.setLength(0);
            sbPay.setLength(0);
            sbRefund.setLength(0);
            sbOutbox.setLength(0);

            int sCnt = 0, bCnt = 0, aCnt = 0, rCnt = 0, oCnt = 0;

            for (int s = cursor; s < batchEnd; s++) {
                ScheduleInfo sched = factory.buildScheduleInfo(s);
                appendCsvLine(sbSched, sched.id(), sched.hallId(), sched.eventDate().toString());
                sCnt++;

                List<BookingAggregate> bookings = factory.buildBookingsForSchedule(s);
                for (BookingAggregate b : bookings) {
                    appendBookingCsv(sbBooking, b);
                    appendSlotCsv(sbSlot, b);
                    bCnt++;

                    for (BookingAddonRow addon : b.addons()) {
                        appendAddonCsv(sbAddon, addon);
                        aCnt++;
                    }
                    appendPaymentCsv(sbPay, b.payment());
                    if (b.refund() != null) {
                        appendRefundCsv(sbRefund, b.refund());
                        rCnt++;
                    }
                    for (OutboxRow outbox : b.outboxEvents()) {
                        appendOutboxCsv(sbOutbox, outbox);
                        oCnt++;
                    }
                }
            }

            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    try (Statement st = conn.createStatement()) {
                        st.execute("SET LOCAL synchronous_commit = off");
                    }
                    PGConnection pgConn = conn.unwrap(PGConnection.class);
                    CopyManager copy = pgConn.getCopyAPI();

                    if (sCnt > 0) {
                        long n = copyAndMerge(conn, copy,
                                "tmp_sched", "hall_day_schedules",
                                "id, hall_id, event_date",
                                sbSched);
                        schedulesInserted.addAndGet(n);
                    }
                    if (bCnt > 0) {
                        long nb = copyAndMerge(conn, copy,
                                "tmp_bookings", "bookings",
                                "id, booking_reference, user_id, user_email, user_name, hall_id, hall_name, hall_address, "
                                        + "event_type, event_date, start_time, end_time, guest_count, status, "
                                        + "base_hall_amount, addons_amount, tax_amount, total_amount, currency, "
                                        + "idempotency_key, expires_at, contact_name, contact_phone, contact_email, "
                                        + "notes, cancellation_reason, cancelled_at, version, created_at, updated_at",
                                sbBooking);
                        bookingsInserted.addAndGet(nb);

                        long ns = copyAndMerge(conn, copy,
                                "tmp_slots", "booking_slots",
                                "id, hall_id, event_date, start_time, end_time, booking_id, status, expires_at, version",
                                sbSlot);
                        slotsInserted.addAndGet(ns);

                        long np = copyAndMerge(conn, copy,
                                "tmp_payments", "payments",
                                "id, booking_id, user_id, gateway_provider, gateway_order_id, gateway_payment_id, "
                                        + "gateway_signature, amount, currency, status, idempotency_key, failure_reason, "
                                        + "version, created_at, updated_at",
                                sbPay);
                        paymentsInserted.addAndGet(np);
                    }
                    if (aCnt > 0) {
                        long na = copyAndMerge(conn, copy,
                                "tmp_addons", "booking_addons",
                                "id, booking_id, service_id, service_name, service_type, quantity, unit_price, total_price",
                                sbAddon);
                        addonsInserted.addAndGet(na);
                    }
                    if (rCnt > 0) {
                        long nr = copyAndMerge(conn, copy,
                                "tmp_refunds", "refunds",
                                "id, booking_id, payment_id, user_id, gateway_refund_id, amount, reason, status, created_at",
                                sbRefund);
                        refundsInserted.addAndGet(nr);
                    }
                    if (oCnt > 0) {
                        long no = copyAndMerge(conn, copy,
                                "tmp_outbox", "outbox_events",
                                "id, aggregate_type, aggregate_id, event_type, payload, status, retry_count, created_at, published_at",
                                sbOutbox);
                        outboxInserted.addAndGet(no);
                    }

                    conn.commit();
                } catch (Exception ex) {
                    conn.rollback();
                    throw ex;
                }
            }

            long doneBookings = bookingsInserted.get();
            if (doneBookings > 0 && (batchEnd == end || doneBookings % 25_000 < batchSize * 2)) {
                log.info("PostgreSQL progress: bookings={} / {}, schedules={} / {}",
                        doneBookings, end == start ? 0 : "batch", schedulesInserted.get(), end);
            }
        }
    }

    private long copyAndMerge(
            Connection conn,
            CopyManager copy,
            String tempTable,
            String targetTable,
            String columns,
            StringBuilder csvData
    ) throws SQLException, IOException {
        try (Statement st = conn.createStatement()) {
            st.execute("CREATE TEMP TABLE " + tempTable + " (LIKE " + targetTable + " INCLUDING DEFAULTS) ON COMMIT DROP");
        }
        copy.copyIn(
                "COPY " + tempTable + " (" + columns + ") FROM STDIN WITH (FORMAT csv, NULL '\\N')",
                new StringReader(csvData.toString())
        );
        try (Statement st = conn.createStatement()) {
            return st.executeUpdate(
                    "INSERT INTO " + targetTable + " (" + columns + ") SELECT " + columns + " FROM " + tempTable
                            + " ON CONFLICT DO NOTHING"
            );
        }
    }

    public void ensureSchema() throws SQLException, IOException {
        String ddl = loadSqlResource("01_postgres_schema.sql");
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            for (String stmt : ddl.split(";")) {
                String trimmed = stmt.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                    st.execute(trimmed);
                }
            }
        }
        log.info("PostgreSQL schema verified/created.");
    }

    public void cleanupPreviousSeed() throws SQLException {
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            conn.setAutoCommit(false);
            if (config.getCleanMode() == SeederConfig.CleanMode.TRUNCATE_ALL) {
                log.warn("PostgreSQL CLEAN MODE = TRUNCATE_ALL: truncating all booking tables!");
                st.execute("TRUNCATE TABLE booking_addons, booking_slots, payments, refunds, outbox_events, bookings, hall_day_schedules CASCADE");
            } else {
                log.info("PostgreSQL CLEAN MODE = LOAD_ONLY: removing prior load-test rows (idem-load-%)...");
                st.executeUpdate("DELETE FROM outbox_events WHERE aggregate_id IN (SELECT id FROM bookings WHERE idempotency_key LIKE 'idem-load-%')");
                st.executeUpdate("DELETE FROM refunds WHERE booking_id IN (SELECT id FROM bookings WHERE idempotency_key LIKE 'idem-load-%')");
                st.executeUpdate("DELETE FROM payments WHERE idempotency_key LIKE 'idem-load-%'");
                st.executeUpdate("DELETE FROM booking_slots WHERE booking_id IN (SELECT id FROM bookings WHERE idempotency_key LIKE 'idem-load-%')");
                st.executeUpdate("DELETE FROM bookings WHERE idempotency_key LIKE 'idem-load-%'");
                st.executeUpdate("DELETE FROM hall_day_schedules WHERE hall_id LIKE 'srv-load-%'");
            }
            conn.commit();
        }
    }

    private void dropSecondaryIndexes() throws SQLException {
        log.info("PostgreSQL: Deferring {} secondary indexes during bulk COPY...", SECONDARY_INDEX_NAMES.size());
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            for (String idx : SECONDARY_INDEX_NAMES) {
                st.execute("DROP INDEX IF EXISTS " + idx);
            }
        }
    }

    private void recreateSecondaryIndexesAndAnalyze() throws SQLException {
        log.info("PostgreSQL: Rebuilding {} secondary indexes...", SECONDARY_INDEX_DDL.size());
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            for (String ddl : SECONDARY_INDEX_DDL) {
                st.execute(ddl);
            }
        }
        analyzeAllTables();
    }

    private void analyzeAllTables() throws SQLException {
        log.info("PostgreSQL: Running ANALYZE on all tables...");
        try (Connection conn = dataSource.getConnection(); Statement st = conn.createStatement()) {
            for (String tbl : List.of("hall_day_schedules", "bookings", "booking_slots", "booking_addons", "payments", "refunds", "outbox_events")) {
                st.execute("ANALYZE " + tbl);
            }
        }
    }

    private String loadSqlResource(String fileName) throws IOException {
        List<Path> candidates = List.of(
                Paths.get("backend/migrations/schema", fileName),
                Paths.get("migrations/schema", fileName),
                Paths.get("../schema", fileName),
                Paths.get("schema", fileName)
        );
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return Files.readString(p, StandardCharsets.UTF_8);
            }
        }
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(fileName)) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        throw new IOException("Schema SQL file not found: " + fileName);
    }

    // -------------------------------------------------------------------------
    // CSV Formatting Helpers
    // -------------------------------------------------------------------------

    private static void appendBookingCsv(StringBuilder sb, BookingAggregate b) {
        appendCsvLine(sb,
                b.bookingId(), b.bookingReference(), b.userId(), b.userEmail(), b.userName(),
                b.hallId(), b.hallName(), b.hallAddress(),
                b.eventType(), b.eventDate().toString(), b.startTime().toString(), b.endTime().toString(),
                b.guestCount(), b.status(),
                b.baseHallAmount().toPlainString(), b.addonsAmount().toPlainString(),
                b.taxAmount().toPlainString(), b.totalAmount().toPlainString(), b.currency(),
                b.idempotencyKey(), ts(b.expiresAt()),
                b.contactName(), b.contactPhone(), b.contactEmail(),
                b.notes(), b.cancellationReason(), ts(b.cancelledAt()),
                b.version(), ts(b.createdAt()), ts(b.updatedAt())
        );
    }

    private static void appendSlotCsv(StringBuilder sb, BookingAggregate b) {
        appendCsvLine(sb,
                b.slotId(), b.hallId(), b.eventDate().toString(),
                b.startTime().toString(), b.endTime().toString(),
                b.bookingId(), b.slotStatus(), ts(b.expiresAt()), b.version()
        );
    }

    private static void appendAddonCsv(StringBuilder sb, BookingAddonRow a) {
        appendCsvLine(sb,
                a.id(), a.bookingId(), a.serviceId(), a.serviceName(), a.serviceType(),
                a.quantity(), a.unitPrice().toPlainString(), a.totalPrice().toPlainString()
        );
    }

    private static void appendPaymentCsv(StringBuilder sb, PaymentRow p) {
        appendCsvLine(sb,
                p.id(), p.bookingId(), p.userId(), p.gatewayProvider(),
                p.gatewayOrderId(), p.gatewayPaymentId(), p.gatewaySignature(),
                p.amount().toPlainString(), p.currency(), p.status(),
                p.idempotencyKey(), p.failureReason(), p.version(),
                ts(p.createdAt()), ts(p.updatedAt())
        );
    }

    private static void appendRefundCsv(StringBuilder sb, RefundRow r) {
        appendCsvLine(sb,
                r.id(), r.bookingId(), r.paymentId(), r.userId(),
                r.gatewayRefundId(), r.amount().toPlainString(),
                r.reason(), r.status(), ts(r.createdAt())
        );
    }

    private static void appendOutboxCsv(StringBuilder sb, OutboxRow o) {
        appendCsvLine(sb,
                o.id(), o.aggregateType(), o.aggregateId(), o.eventType(),
                o.payload(), o.status(), o.retryCount(),
                ts(o.createdAt()), ts(o.publishedAt())
        );
    }

    private static String ts(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    private static void appendCsvLine(StringBuilder sb, Object... fields) {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            Object val = fields[i];
            if (val == null) {
                sb.append("\\N");
            } else if (val instanceof Number) {
                sb.append(val);
            } else {
                String s = val.toString();
                sb.append('"');
                for (int c = 0; c < s.length(); c++) {
                    char ch = s.charAt(c);
                    if (ch == '"') {
                        sb.append("\"\"");
                    } else {
                        sb.append(ch);
                    }
                }
                sb.append('"');
            }
        }
        sb.append('\n');
    }

    public HikariDataSource getDataSource() {
        return dataSource;
    }

    @Override
    public void close() {
        dataSource.close();
    }
}
