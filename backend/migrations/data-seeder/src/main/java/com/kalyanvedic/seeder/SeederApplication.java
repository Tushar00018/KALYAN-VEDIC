package com.kalyanvedic.seeder;

import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory;
import com.kalyanvedic.seeder.loader.ElasticsearchBulkLoader;
import com.kalyanvedic.seeder.loader.MongoBulkLoader;
import com.kalyanvedic.seeder.loader.PostgresBulkLoader;
import com.kalyanvedic.seeder.model.SeedPlan;
import com.kalyanvedic.seeder.verify.VerificationRunner;
import com.mongodb.client.MongoDatabase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * CLI Entrypoint for the Kalyan Vedic 1M Load-Test Data Seeder & Verifier.
 */
public class SeederApplication {

    private static final Logger log = LoggerFactory.getLogger(SeederApplication.class);

    public static void main(String[] args) throws Exception {
        long globalStart = System.currentTimeMillis();
        SeederConfig config = SeederConfig.load(args);
        SeedPlan plan = SeedPlan.from(config);

        log.info("============================================================");
        log.info("Kalyan Vedic Large-Scale Data Seeder");
        log.info("  Targets        : {}", config.getTargets());
        log.info("  Seed / Threads : {} / {} workers", plan.seed(), config.getThreads());
        log.info("  Batches        : mongo={}, postgres={}, elastic={}",
                config.getMongoBatchSize(), config.getPostgresBatchSize(), config.getElasticBatchSize());
        log.info("  Clean / Defer  : cleanBeforeSeed={} ({}), deferIndexes={}",
                config.isCleanBeforeSeed(), config.getCleanMode(), config.isDeferIndexes());
        log.info("  Mongo Target   : users={}, services(+resources)={}, reviews={}, audits={}, notifications={} (total={})",
                plan.userCount(), plan.serviceCount(), plan.reviewCount(), plan.auditCount(),
                plan.notificationCount(), plan.expectedMongoTotal());
        log.info("  Postgres Target: schedules={}, bookings={}, slots={}, payments={}",
                plan.scheduleCount(), plan.bookingCount(), plan.bookingCount(), plan.bookingCount());
        log.info("  Elastic Target : services={}, audit={} (total={})",
                plan.serviceCount(), plan.auditCount(), plan.expectedElasticTotal());
        log.info("============================================================");

        DeterministicEntityFactory factory = (config.isVerifyOnly() || config.isCleanOnly())
                ? null
                : new DeterministicEntityFactory(plan, config.getTestPassword());

        boolean runPg = config.getTargets().contains("postgres");
        boolean runMongo = config.getTargets().contains("mongo");
        boolean runElastic = config.getTargets().contains("elastic");

        Map<String, Long> pgStats = new LinkedHashMap<>();
        Map<String, Long> mongoStats = new LinkedHashMap<>();
        Map<String, Long> esStats = new LinkedHashMap<>();

        try (PostgresBulkLoader pgLoader = runPg ? new PostgresBulkLoader(config) : null;
             MongoBulkLoader mongoLoader = runMongo ? new MongoBulkLoader(config) : null) {

            ElasticsearchBulkLoader esLoader = runElastic ? new ElasticsearchBulkLoader(config) : null;

            if (config.isCleanOnly()) {
                if (pgLoader != null) {
                    pgLoader.ensureSchema();
                    pgLoader.cleanupPreviousSeed();
                }
                if (mongoLoader != null) {
                    mongoLoader.cleanupPreviousSeed();
                }
                if (esLoader != null && esLoader.isReachable()) {
                    esLoader.cleanupPreviousSeed();
                }
            } else if (!config.isVerifyOnly()) {
                // Run MongoDB, PostgreSQL, and Elasticsearch concurrently since generator is stateless & O(1)
                CompletableFuture<Void> pgFuture = runPg
                        ? CompletableFuture.runAsync(() -> {
                            try {
                                pgStats.putAll(pgLoader.loadAll(plan, factory));
                            } catch (Exception e) {
                                throw new RuntimeException("PostgreSQL load failed", e);
                            }
                        })
                        : CompletableFuture.completedFuture(null);

                CompletableFuture<Void> mongoFuture = runMongo
                        ? CompletableFuture.runAsync(() -> {
                            try {
                                mongoStats.putAll(mongoLoader.loadAll(plan, factory));
                            } catch (Exception e) {
                                throw new RuntimeException("MongoDB load failed", e);
                            }
                        })
                        : CompletableFuture.completedFuture(null);

                CompletableFuture<Void> esFuture = runElastic
                        ? CompletableFuture.runAsync(() -> {
                            try {
                                esStats.putAll(esLoader.loadAll(plan, factory));
                            } catch (Exception e) {
                                throw new RuntimeException("Elasticsearch load failed", e);
                            }
                        })
                        : CompletableFuture.completedFuture(null);

                CompletableFuture.allOf(pgFuture, mongoFuture, esFuture).join();
            }

            if (config.isVerifyOnly() || (config.isVerifyAfterSeed() && !config.isCleanOnly())) {
                DataSource pgDs = pgLoader != null ? pgLoader.getDataSource() : null;
                MongoDatabase mongoDb = mongoLoader != null ? mongoLoader.getDatabase() : null;
                var report = new VerificationRunner().run(config, pgDs, mongoDb, esLoader);
                if (!report.passed()) {
                    log.error("Verification detected integrity violations. See report for details.");
                    System.exit(2);
                }
            }
        }

        long elapsedSec = Math.max(1, (System.currentTimeMillis() - globalStart) / 1000);
        log.info("All requested operations finished cleanly in {} seconds.", elapsedSec);
    }
}
