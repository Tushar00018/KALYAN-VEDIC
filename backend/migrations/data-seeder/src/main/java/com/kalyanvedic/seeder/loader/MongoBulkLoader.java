package com.kalyanvedic.seeder.loader;

import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory;
import com.kalyanvedic.seeder.model.SeedPlan;
import com.mongodb.ConnectionString;
import com.mongodb.MongoBulkWriteException;
import com.mongodb.MongoClientSettings;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.InsertManyOptions;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

/**
 * High-throughput streaming MongoDB bulk loader using {@code insertMany(ordered=false)}
 * partitioned across parallel worker threads with constant memory footprint and restartable
 * duplicate-key tolerance.
 */
public class MongoBulkLoader implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MongoBulkLoader.class);
    private static final InsertManyOptions UNORDERED = new InsertManyOptions().ordered(false);

    private final SeederConfig config;
    private final MongoClient client;
    private final MongoDatabase db;

    public MongoBulkLoader(SeederConfig config) {
        this.config = config;
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(config.getMongoUri()))
                .applyToConnectionPoolSettings(b -> b
                        .maxSize(Math.max(12, config.getThreads() * 2 + 4))
                        .minSize(2))
                .writeConcern(WriteConcern.W1)
                .build();
        this.client = MongoClients.create(settings);
        this.db = this.client.getDatabase(config.getMongoDatabase());
    }

    public Map<String, Long> loadAll(SeedPlan plan, DeterministicEntityFactory factory) throws Exception {
        long t0 = System.currentTimeMillis();

        if (config.isCleanBeforeSeed()) {
            cleanupPreviousSeed();
        }

        if (config.isDeferIndexes()) {
            dropSecondaryIndexes();
        } else {
            ensureAllIndexes();
        }

        Map<String, Long> stats = new LinkedHashMap<>();

        stats.put("user", loadCollection("user", plan.userCount(), factory::buildUserDocument));
        stats.put("resource", loadCollection("resource", plan.serviceCount(), factory::buildResourceDocument));
        stats.put("service", loadCollection("service", plan.serviceCount(), i -> {
            var info = factory.buildServiceInfo(i, true);
            return factory.buildServiceMongoDocument(info);
        }));
        stats.put("review", loadCollection("review", plan.reviewCount(), factory::buildReviewDocument));
        stats.put("audit", loadCollection("audit", plan.auditCount(), i -> factory.buildAudit(i).mongoDoc()));
        stats.put("notifications", loadCollection("notifications", plan.notificationCount(), factory::buildNotificationDocument));

        ensureAllIndexes();

        long elapsed = System.currentTimeMillis() - t0;
        long total = stats.values().stream().mapToLong(Long::longValue).sum();
        log.info("MongoDB bulk load completed in {} ms ({} total documents inserted: {})", elapsed, total, stats);
        return stats;
    }

    private long loadCollection(String collectionName, int totalCount, IntFunction<Document> builder) throws Exception {
        if (totalCount <= 0) {
            return 0L;
        }
        MongoCollection<Document> col = db.getCollection(collectionName);
        int batchSize = Math.max(100, config.getMongoBatchSize());
        int workers = Math.min(config.getThreads(), Math.max(1, (totalCount + batchSize - 1) / batchSize));

        log.info("MongoDB [{}]: Loading {} documents using {} threads (batch={})...",
                collectionName, totalCount, workers, batchSize);

        AtomicLong inserted = new AtomicLong();
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int w = 0; w < workers; w++) {
                final int workerId = w;
                futures.add(pool.submit(() -> {
                    int start = (int) (((long) totalCount * workerId) / workers);
                    int end = (int) (((long) totalCount * (workerId + 1)) / workers);
                    List<Document> batch = new ArrayList<>(batchSize);
                    for (int i = start; i < end; i++) {
                        batch.add(builder.apply(i));
                        if (batch.size() >= batchSize || i == end - 1) {
                            long n = insertBatchIdempotent(col, batch);
                            long totalDone = inserted.addAndGet(n);
                            batch.clear();
                            if (totalCount >= 50_000 && (totalDone % 50_000 < batchSize)) {
                                log.info("MongoDB [{}] progress: ~{} / {}", collectionName, totalDone, totalCount);
                            }
                        }
                    }
                    return null;
                }));
            }
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }
        return inserted.get();
    }

    private long insertBatchIdempotent(MongoCollection<Document> col, List<Document> batch) {
        try {
            col.insertMany(batch, UNORDERED);
            return batch.size();
        } catch (MongoBulkWriteException ex) {
            boolean allDuplicates = ex.getWriteErrors().stream().allMatch(err -> err.getCode() == 11000);
            if (!allDuplicates) {
                throw ex;
            }
            return ex.getWriteResult() != null ? ex.getWriteResult().getInsertedCount() : 0L;
        }
    }

    public void cleanupPreviousSeed() {
        List<String> collections = List.of("user", "resource", "service", "review", "audit", "notifications");
        if (config.getCleanMode() == SeederConfig.CleanMode.TRUNCATE_ALL) {
            log.warn("MongoDB CLEAN MODE = TRUNCATE_ALL: clearing all documents in {}", collections);
            for (String c : collections) {
                db.getCollection(c).deleteMany(new Document());
            }
        } else {
            log.info("MongoDB CLEAN MODE = LOAD_ONLY: removing prior *-load-* documents...");
            Bson loadIdFilter = Filters.regex("_id", "^(usr|res|srv|rev|aud|ntf)-load-");
            for (String c : collections) {
                long deleted = db.getCollection(c).deleteMany(loadIdFilter).getDeletedCount();
                if (deleted > 0) {
                    log.info("MongoDB [{}]: removed {} prior load-test docs", c, deleted);
                }
            }
        }
    }

    private void dropSecondaryIndexes() {
        log.info("MongoDB: Deferring non-unique secondary indexes during bulk insert...");
        dropIndexSafe("user", "idx_user_type_status");
        dropIndexSafe("service", "idx_service_owner_status");
        dropIndexSafe("service", "idx_service_discover_compound");
        dropIndexSafe("service", "idx_service_name");
        dropIndexSafe("service", "idx_service_city");
        dropIndexSafe("service", "idx_service_created_desc");
        dropIndexSafe("review", "idx_review_service_created");
        dropIndexSafe("review", "idx_review_user");
        dropIndexSafe("audit", "idx_audit_user_type_created");
        dropIndexSafe("audit", "idx_audit_type_created");
        dropIndexSafe("notifications", "idx_notification_user_created");
        dropIndexSafe("notifications", "idx_notification_user_read");
    }

    private void dropIndexSafe(String collection, String indexName) {
        try {
            db.getCollection(collection).dropIndex(indexName);
        } catch (Exception ignored) {
            // Index may not exist yet
        }
    }

    public void ensureAllIndexes() {
        log.info("MongoDB: Ensuring unique & secondary indexes across all collections...");
        db.getCollection("user").createIndex(Indexes.ascending("email"), new IndexOptions().unique(true).name("uk_user_email"));
        db.getCollection("user").createIndex(Indexes.ascending("mobile"), new IndexOptions().unique(true).name("uk_user_mobile"));
        db.getCollection("user").createIndex(Indexes.compoundIndex(Indexes.ascending("type"), Indexes.ascending("status")),
                new IndexOptions().name("idx_user_type_status"));

        db.getCollection("service").createIndex(Indexes.compoundIndex(Indexes.ascending("ownerId"), Indexes.ascending("status")),
                new IndexOptions().name("idx_service_owner_status"));
        db.getCollection("service").createIndex(Indexes.compoundIndex(
                        Indexes.ascending("status"), Indexes.ascending("serviceType"),
                        Indexes.ascending("city"), Indexes.ascending("price")),
                new IndexOptions().name("idx_service_discover_compound"));
        db.getCollection("service").createIndex(Indexes.ascending("serviceName"), new IndexOptions().name("idx_service_name"));
        db.getCollection("service").createIndex(Indexes.ascending("city"), new IndexOptions().name("idx_service_city"));
        db.getCollection("service").createIndex(Indexes.descending("createdAt"), new IndexOptions().name("idx_service_created_desc"));

        db.getCollection("review").createIndex(Indexes.compoundIndex(Indexes.ascending("serviceId"), Indexes.descending("createdAt")),
                new IndexOptions().name("idx_review_service_created"));
        db.getCollection("review").createIndex(Indexes.ascending("userId"), new IndexOptions().name("idx_review_user"));

        db.getCollection("audit").createIndex(Indexes.compoundIndex(
                        Indexes.ascending("userId"), Indexes.ascending("type"), Indexes.descending("createdDate")),
                new IndexOptions().name("idx_audit_user_type_created"));
        db.getCollection("audit").createIndex(Indexes.compoundIndex(Indexes.ascending("type"), Indexes.descending("createdDate")),
                new IndexOptions().name("idx_audit_type_created"));

        db.getCollection("notifications").createIndex(Indexes.ascending("eventId"),
                new IndexOptions().unique(true).name("uk_notification_event_id"));
        db.getCollection("notifications").createIndex(Indexes.compoundIndex(Indexes.ascending("userId"), Indexes.descending("createdAt")),
                new IndexOptions().name("idx_notification_user_created"));
        db.getCollection("notifications").createIndex(Indexes.compoundIndex(Indexes.ascending("userId"), Indexes.ascending("read")),
                new IndexOptions().name("idx_notification_user_read"));
    }

    public MongoDatabase getDatabase() {
        return db;
    }

    @Override
    public void close() {
        client.close();
    }
}
