package com.kalyanvedic.seeder.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.loader.ElasticsearchBulkLoader;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Aggregates;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.*;

/**
 * Post-load validation & consistency auditor across PostgreSQL, MongoDB, and Elasticsearch.
 * Produces console summary plus Markdown and JSON execution reports.
 */
public class VerificationRunner {

    private static final Logger log = LoggerFactory.getLogger(VerificationRunner.class);
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    public record VerificationReport(
            Instant generatedAt,
            Map<String, Long> postgresCounts,
            Map<String, Long> mongoCounts,
            Map<String, Long> elasticCounts,
            Map<String, Long> bookingStatusDist,
            Map<String, Long> auditTypeDist,
            Map<String, Long> invariantViolations,
            boolean passed
    ) {}

    public VerificationReport run(
            SeederConfig config,
            DataSource pgDataSource,
            MongoDatabase mongoDb,
            ElasticsearchBulkLoader esLoader
    ) throws Exception {
        Map<String, Long> pgCounts = new LinkedHashMap<>();
        Map<String, Long> mongoCounts = new LinkedHashMap<>();
        Map<String, Long> esCounts = new LinkedHashMap<>();
        Map<String, Long> bookingStatusDist = new LinkedHashMap<>();
        Map<String, Long> auditTypeDist = new LinkedHashMap<>();
        Map<String, Long> violations = new LinkedHashMap<>();

        if (pgDataSource != null && config.getTargets().contains("postgres")) {
            verifyPostgres(pgDataSource, pgCounts, bookingStatusDist, violations);
        }

        if (mongoDb != null && config.getTargets().contains("mongo")) {
            verifyMongo(mongoDb, mongoCounts, auditTypeDist, violations);
        }

        if (pgDataSource != null && mongoDb != null
                && config.getTargets().contains("postgres")
                && config.getTargets().contains("mongo")) {
            verifyCrossDatabaseReferences(pgDataSource, mongoDb, violations);
        }

        if (esLoader != null && config.getTargets().contains("elastic") && esLoader.isReachable()) {
            long svcCount = esLoader.countIndex("services");
            long audCount = esLoader.countIndex("audit");
            esCounts.put("services", svcCount);
            esCounts.put("audit", audCount);

            if (mongoCounts.containsKey("service")) {
                long diffSvc = Math.abs(mongoCounts.get("service") - svcCount);
                violations.put("es_mongo_services_parity_diff", diffSvc);
            }
            if (mongoCounts.containsKey("audit")) {
                long diffAud = Math.abs(mongoCounts.get("audit") - audCount);
                violations.put("es_mongo_audit_parity_diff", diffAud);
            }
        }

        boolean passed = violations.values().stream().allMatch(v -> v == 0L);
        VerificationReport report = new VerificationReport(
                Instant.now(),
                pgCounts,
                mongoCounts,
                esCounts,
                bookingStatusDist,
                auditTypeDist,
                violations,
                passed
        );

        printReport(report);
        writeReportFiles(config.getReportDir(), report);
        return report;
    }

    private void verifyPostgres(
            DataSource ds,
            Map<String, Long> pgCounts,
            Map<String, Long> bookingStatusDist,
            Map<String, Long> violations
    ) throws SQLException {
        List<String> tables = List.of(
                "hall_day_schedules", "bookings", "booking_slots",
                "booking_addons", "payments", "refunds", "outbox_events"
        );
        try (Connection conn = ds.getConnection(); Statement st = conn.createStatement()) {
            for (String t : tables) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + t)) {
                    if (rs.next()) {
                        pgCounts.put(t, rs.getLong(1));
                    }
                }
            }

            try (ResultSet rs = st.executeQuery("SELECT status, COUNT(*) FROM bookings GROUP BY status ORDER BY 2 DESC")) {
                while (rs.next()) {
                    bookingStatusDist.put(rs.getString(1), rs.getLong(2));
                }
            }

            Map<String, String> invariantQueries = new LinkedHashMap<>();
            invariantQueries.put("pg_orphaned_booking_slots",
                    "SELECT COUNT(*) FROM booking_slots s LEFT JOIN bookings b ON s.booking_id = b.id WHERE b.id IS NULL");
            invariantQueries.put("pg_bookings_missing_slot",
                    "SELECT COUNT(*) FROM bookings b LEFT JOIN booking_slots s ON b.id = s.booking_id WHERE s.id IS NULL");
            invariantQueries.put("pg_bookings_missing_schedule_anchor",
                    "SELECT COUNT(*) FROM bookings b LEFT JOIN hall_day_schedules h ON h.hall_id = b.hall_id AND h.event_date = b.event_date WHERE h.id IS NULL");
            invariantQueries.put("pg_orphaned_payments",
                    "SELECT COUNT(*) FROM payments p LEFT JOIN bookings b ON p.booking_id = b.id WHERE b.id IS NULL");
            invariantQueries.put("pg_orphaned_refunds",
                    "SELECT COUNT(*) FROM refunds r LEFT JOIN bookings b ON r.booking_id = b.id WHERE b.id IS NULL");
            invariantQueries.put("pg_invalid_pricing_math",
                    "SELECT COUNT(*) FROM bookings WHERE ABS((base_hall_amount + addons_amount + tax_amount) - total_amount) > 0.02");
            invariantQueries.put("pg_overlapping_active_slots",
                    "SELECT COUNT(*) FROM booking_slots s1 JOIN booking_slots s2 ON s1.hall_id = s2.hall_id "
                            + "AND s1.event_date = s2.event_date AND s1.id < s2.id "
                            + "AND s1.start_time < s2.end_time AND s1.end_time > s2.start_time "
                            + "WHERE s1.status IN ('BOOKED','HELD') AND s2.status IN ('BOOKED','HELD')");
            invariantQueries.put("pg_null_mandatory_booking_fields",
                    "SELECT COUNT(*) FROM bookings WHERE booking_reference IS NULL OR user_id IS NULL OR hall_id IS NULL OR idempotency_key IS NULL");

            for (var entry : invariantQueries.entrySet()) {
                try (ResultSet rs = st.executeQuery(entry.getValue())) {
                    if (rs.next()) {
                        violations.put(entry.getKey(), rs.getLong(1));
                    }
                }
            }
        }
    }

    private void verifyMongo(
            MongoDatabase db,
            Map<String, Long> mongoCounts,
            Map<String, Long> auditTypeDist,
            Map<String, Long> violations
    ) {
        for (String col : List.of("user", "resource", "service", "review", "audit", "notifications")) {
            mongoCounts.put(col, db.getCollection(col).countDocuments());
        }

        for (Document doc : db.getCollection("audit").aggregate(List.of(
                Aggregates.group("$type", com.mongodb.client.model.Accumulators.sum("count", 1L))
        ))) {
            auditTypeDist.put(String.valueOf(doc.get("_id")), ((Number) doc.get("count")).longValue());
        }

        violations.put("mongo_user_null_fields", db.getCollection("user").countDocuments(new Document("$or", List.of(
                new Document("email", null), new Document("mobile", null),
                new Document("type", null), new Document("status", null)
        ))));
        violations.put("mongo_service_null_fields", db.getCollection("service").countDocuments(new Document("$or", List.of(
                new Document("ownerId", null), new Document("serviceName", null),
                new Document("serviceType", null), new Document("resource", null)
        ))));
        violations.put("mongo_review_invalid_rating", db.getCollection("review").countDocuments(new Document("$or", List.of(
                new Document("rating", new Document("$lt", 1)),
                new Document("rating", new Document("$gt", 5)),
                new Document("serviceId", null)
        ))));
        violations.put("mongo_notification_null_fields", db.getCollection("notifications").countDocuments(new Document("$or", List.of(
                new Document("eventId", null), new Document("userId", null), new Document("type", null)
        ))));
    }

    private void verifyCrossDatabaseReferences(
            DataSource pgDataSource,
            MongoDatabase mongoDb,
            Map<String, Long> violations
    ) throws SQLException {
        Set<String> sampleUserIds = new LinkedHashSet<>();
        Set<String> sampleHallIds = new LinkedHashSet<>();

        try (Connection conn = pgDataSource.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT user_id, hall_id FROM bookings LIMIT 500")) {
            while (rs.next()) {
                sampleUserIds.add(rs.getString(1));
                sampleHallIds.add(rs.getString(2));
            }
        }

        if (!sampleUserIds.isEmpty()) {
            MongoCollection<Document> userCol = mongoDb.getCollection("user");
            long foundUsers = userCol.countDocuments(new Document("_id", new Document("$in", sampleUserIds)));
            violations.put("cross_db_missing_booking_users_in_sample_500", sampleUserIds.size() - foundUsers);
        }

        if (!sampleHallIds.isEmpty()) {
            MongoCollection<Document> svcCol = mongoDb.getCollection("service");
            long foundHalls = svcCol.countDocuments(new Document("_id", new Document("$in", sampleHallIds)));
            violations.put("cross_db_missing_booking_halls_in_sample_500", sampleHallIds.size() - foundHalls);
        }
    }

    private void printReport(VerificationReport report) {
        log.info("============================================================");
        log.info("KALYAN VEDIC - DATA VERIFICATION REPORT ({})", report.generatedAt());
        log.info("============================================================");
        if (!report.mongoCounts().isEmpty()) {
            long total = report.mongoCounts().values().stream().mapToLong(Long::longValue).sum();
            log.info("MongoDB Collections (total={}): {}", total, report.mongoCounts());
        }
        if (!report.postgresCounts().isEmpty()) {
            long total = report.postgresCounts().values().stream().mapToLong(Long::longValue).sum();
            log.info("PostgreSQL Tables   (total={}): {}", total, report.postgresCounts());
        }
        if (!report.elasticCounts().isEmpty()) {
            long total = report.elasticCounts().values().stream().mapToLong(Long::longValue).sum();
            log.info("Elasticsearch Idx   (total={}): {}", total, report.elasticCounts());
        }
        if (!report.bookingStatusDist().isEmpty()) {
            log.info("Booking Status Distribution : {}", report.bookingStatusDist());
        }
        if (!report.auditTypeDist().isEmpty()) {
            log.info("Audit Type Distribution     : {}", report.auditTypeDist());
        }
        log.info("Integrity & Consistency Checks (all should be 0): {}", report.invariantViolations());
        log.info("FINAL VERIFICATION STATUS: {}", report.passed() ? "PASSED" : "FAILED");
        log.info("============================================================");
    }

    private void writeReportFiles(Path reportDir, VerificationReport report) throws IOException {
        Files.createDirectories(reportDir);
        Path jsonPath = reportDir.resolve("last_seed_report.json");
        Files.writeString(jsonPath, JSON.writeValueAsString(report), StandardCharsets.UTF_8);

        StringBuilder md = new StringBuilder();
        md.append("# Kalyan Vedic - Load Test Seed Execution Report\n\n");
        md.append("- **Generated At**: `").append(report.generatedAt()).append("`\n");
        md.append("- **Verification Status**: **").append(report.passed() ? "PASSED" : "FAILED").append("**\n\n");

        appendSectionTable(md, "MongoDB Collections", "Collection", report.mongoCounts());
        appendSectionTable(md, "PostgreSQL Tables", "Table", report.postgresCounts());
        appendSectionTable(md, "Elasticsearch Indices", "Index", report.elasticCounts());
        appendSectionTable(md, "Booking Status Distribution", "Status", report.bookingStatusDist());
        appendSectionTable(md, "Audit Event Distribution", "AuditType", report.auditTypeDist());
        appendSectionTable(md, "Referential & Data Integrity Violations (Expected: 0)", "Check", report.invariantViolations());

        Path mdPath = reportDir.resolve("last_seed_report.md");
        Files.writeString(mdPath, md.toString(), StandardCharsets.UTF_8);
        log.info("Reports written to {} and {}", mdPath.toAbsolutePath(), jsonPath.toAbsolutePath());
    }

    private static void appendSectionTable(StringBuilder md, String title, String keyHeader, Map<String, Long> data) {
        if (data.isEmpty()) {
            return;
        }
        md.append("## ").append(title).append("\n\n");
        md.append("| ").append(keyHeader).append(" | Count |\n| :--- | ---: |\n");
        long sum = 0;
        for (var e : data.entrySet()) {
            md.append("| `").append(e.getKey()).append("` | ").append(String.format("%,d", e.getValue())).append(" |\n");
            sum += e.getValue();
        }
        if (!title.contains("Violations")) {
            md.append("| **TOTAL** | **").append(String.format("%,d", sum)).append("** |\n");
        }
        md.append("\n");
    }
}
