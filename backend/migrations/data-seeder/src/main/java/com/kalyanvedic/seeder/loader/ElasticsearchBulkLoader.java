package com.kalyanvedic.seeder.loader;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory;
import com.kalyanvedic.seeder.model.SeedPlan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;

/**
 * Streaming Elasticsearch bulk indexer using JDK 21 HttpClient and the {@code /_bulk} NDJSON API.
 * Mirrors {@code ServiceIndex} ("services") and {@code AuditIndex} ("audit") mappings exactly,
 * supports Basic Auth & Elastic Cloud API keys, tunes refresh_interval during load, and
 * handles unreachable clusters gracefully.
 */
public class ElasticsearchBulkLoader {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchBulkLoader.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final SeederConfig config;
    private final String baseUri;
    private final HttpClient http;
    private final String authHeader;

    public ElasticsearchBulkLoader(SeederConfig config) {
        this.config = config;
        this.baseUri = config.getElasticUri().replaceAll("/+$", "");
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.authHeader = resolveAuthHeader(config);
    }

    private static String resolveAuthHeader(SeederConfig config) {
        if (config.getElasticToken() != null && !config.getElasticToken().isBlank()) {
            return "ApiKey " + config.getElasticToken().trim();
        }
        if (config.getElasticUsername() != null && !config.getElasticUsername().isBlank()
                && config.getElasticPassword() != null && !config.getElasticPassword().isBlank()) {
            String raw = config.getElasticUsername() + ":" + config.getElasticPassword();
            return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
        }
        return null;
    }

    public boolean isReachable() {
        try {
            HttpResponse<String> resp = send("GET", "/", null, Duration.ofSeconds(4));
            return resp.statusCode() >= 200 && resp.statusCode() < 300;
        } catch (Exception ex) {
            log.warn("Elasticsearch is not reachable at {} ({}). Skipping ES operations.", baseUri, ex.getMessage());
            return false;
        }
    }

    public Map<String, Long> loadAll(SeedPlan plan, DeterministicEntityFactory factory) throws Exception {
        Map<String, Long> stats = new LinkedHashMap<>();
        if (!isReachable()) {
            stats.put("services", 0L);
            stats.put("audit", 0L);
            return stats;
        }

        long t0 = System.currentTimeMillis();
        ensureIndices();

        if (config.isCleanBeforeSeed()) {
            cleanupPreviousSeed();
        }

        if (config.isDeferIndexes()) {
            setRefreshInterval("services", "-1");
            setRefreshInterval("audit", "-1");
        }

        try {
            long svcCount = bulkIndex("services", plan.serviceCount(), i -> {
                var info = factory.buildServiceInfo(i, true);
                return new IndexItem(info.id(), factory.buildServiceElasticMap(info));
            });
            stats.put("services", svcCount);

            long audCount = bulkIndex("audit", plan.auditCount(), i -> {
                var pair = factory.buildAudit(i);
                return new IndexItem(pair.esId(), pair.esMap());
            });
            stats.put("audit", audCount);
        } finally {
            if (config.isDeferIndexes()) {
                setRefreshInterval("services", "1s");
                setRefreshInterval("audit", "1s");
            }
            refreshIndices();
        }

        long elapsed = System.currentTimeMillis() - t0;
        log.info("Elasticsearch bulk indexing completed in {} ms ({})", elapsed, stats);
        return stats;
    }

    public record IndexItem(String id, Map<String, Object> source) {}

    private long bulkIndex(String indexName, int totalCount, IntFunction<IndexItem> supplier) throws Exception {
        if (totalCount <= 0) {
            return 0L;
        }
        int batchSize = Math.max(100, config.getElasticBatchSize());
        int workers = Math.min(config.getThreads(), Math.max(1, (totalCount + batchSize - 1) / batchSize));

        log.info("Elasticsearch [{}]: Bulk indexing {} documents using {} threads (batch={})...",
                indexName, totalCount, workers, batchSize);

        AtomicLong indexed = new AtomicLong();
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int w = 0; w < workers; w++) {
                final int workerId = w;
                futures.add(pool.submit(() -> {
                    int start = (int) (((long) totalCount * workerId) / workers);
                    int end = (int) (((long) totalCount * (workerId + 1)) / workers);
                    StringBuilder ndjson = new StringBuilder(batchSize * 512);
                    int inBatch = 0;

                    for (int i = start; i < end; i++) {
                        IndexItem item = supplier.apply(i);
                        ndjson.append("{\"index\":{\"_index\":\"").append(indexName)
                                .append("\",\"_id\":\"").append(item.id()).append("\"}}\n");
                        ndjson.append(JSON.writeValueAsString(item.source())).append('\n');
                        inBatch++;

                        if (inBatch >= batchSize || i == end - 1) {
                            sendBulkWithRetry(ndjson.toString(), inBatch);
                            long done = indexed.addAndGet(inBatch);
                            ndjson.setLength(0);
                            inBatch = 0;
                            if (totalCount >= 50_000 && (done % 50_000 < batchSize)) {
                                log.info("Elasticsearch [{}] progress: ~{} / {}", indexName, done, totalCount);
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
        return indexed.get();
    }

    private void sendBulkWithRetry(String ndjson, int expectedCount) throws Exception {
        int maxAttempts = 4;
        long backoffMs = 500L;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            HttpResponse<String> resp = send("POST", "/_bulk", ndjson, Duration.ofSeconds(30), "application/x-ndjson");
            int code = resp.statusCode();
            if (code == 429 || code == 503 || code == 502) {
                if (attempt == maxAttempts) {
                    throw new IOException("Elasticsearch _bulk throttled/unavailable after retries: HTTP " + code);
                }
                Thread.sleep(backoffMs);
                backoffMs *= 2;
                continue;
            }
            if (code < 200 || code >= 300) {
                throw new IOException("Elasticsearch _bulk failed HTTP " + code + ": " + truncate(resp.body(), 400));
            }
            JsonNode root = JSON.readTree(resp.body());
            if (root.path("errors").asBoolean(false)) {
                String firstError = findFirstBulkError(root);
                throw new IOException("Elasticsearch _bulk item errors (batch=" + expectedCount + "): " + firstError);
            }
            return;
        }
    }

    private static String findFirstBulkError(JsonNode root) {
        for (JsonNode item : root.path("items")) {
            JsonNode op = item.elements().next();
            if (op.has("error")) {
                return op.get("error").toString();
            }
        }
        return "unknown error";
    }

    public void ensureIndices() throws Exception {
        JsonNode mappingsRoot = JSON.readTree(loadMappingsJson());
        for (String idx : List.of("services", "audit")) {
            HttpResponse<String> head = send("HEAD", "/" + idx, null, Duration.ofSeconds(5));
            if (head.statusCode() == 404) {
                String body = JSON.writeValueAsString(mappingsRoot.get(idx));
                HttpResponse<String> put = send("PUT", "/" + idx, body, Duration.ofSeconds(10), "application/json");
                if (put.statusCode() < 200 || put.statusCode() >= 300) {
                    throw new IOException("Failed to create index '" + idx + "': HTTP " + put.statusCode() + " " + put.body());
                }
                log.info("Elasticsearch: Created index '{}' with exact schema mappings.", idx);
            }
        }
    }

    public void cleanupPreviousSeed() throws Exception {
        if (config.getCleanMode() == SeederConfig.CleanMode.TRUNCATE_ALL) {
            log.warn("Elasticsearch CLEAN MODE = TRUNCATE_ALL: recreating indices services, audit...");
            send("DELETE", "/services", null, Duration.ofSeconds(10));
            send("DELETE", "/audit", null, Duration.ofSeconds(10));
            ensureIndices();
        } else {
            log.info("Elasticsearch CLEAN MODE = LOAD_ONLY: deleting prior srv-load-* and aud-load-* docs...");
            send("POST", "/services/_delete_by_query?conflicts=proceed",
                    "{\"query\":{\"prefix\":{\"_id\":\"srv-load-\"}}}", Duration.ofSeconds(30), "application/json");
            send("POST", "/audit/_delete_by_query?conflicts=proceed",
                    "{\"query\":{\"prefix\":{\"_id\":\"aud-load-\"}}}", Duration.ofSeconds(30), "application/json");
        }
    }

    private void setRefreshInterval(String indexName, String interval) {
        try {
            String body = String.format("{\"index\":{\"refresh_interval\":\"%s\"}}", interval);
            send("PUT", "/" + indexName + "/_settings", body, Duration.ofSeconds(5), "application/json");
        } catch (Exception ex) {
            log.warn("Failed to set refresh_interval={} on {}: {}", interval, indexName, ex.getMessage());
        }
    }

    private void refreshIndices() {
        try {
            send("POST", "/services,audit/_refresh", null, Duration.ofSeconds(15));
        } catch (Exception ex) {
            log.warn("Elasticsearch refresh warning: {}", ex.getMessage());
        }
    }

    public long countIndex(String indexName) {
        try {
            HttpResponse<String> resp = send("GET", "/" + indexName + "/_count", null, Duration.ofSeconds(5));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                return JSON.readTree(resp.body()).path("count").asLong(-1);
            }
        } catch (Exception ignored) {
            // Return -1 if unavailable
        }
        return -1L;
    }

    public Map<String, Long> aggregateTerms(String indexName, String field) {
        Map<String, Long> map = new LinkedHashMap<>();
        try {
            String query = String.format("{\"size\":0,\"aggs\":{\"by_field\":{\"terms\":{\"field\":\"%s\",\"size\":20}}}}", field);
            HttpResponse<String> resp = send("POST", "/" + indexName + "/_search", query, Duration.ofSeconds(10), "application/json");
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                JsonNode buckets = JSON.readTree(resp.body()).path("aggregations").path("by_field").path("buckets");
                for (JsonNode b : buckets) {
                    map.put(b.path("key").asText(), b.path("doc_count").asLong());
                }
            }
        } catch (Exception ignored) {
            // Best-effort verification
        }
        return map;
    }

    private HttpResponse<String> send(String method, String path, String body, Duration timeout)
            throws IOException, InterruptedException {
        return send(method, path, body, timeout, null);
    }

    private HttpResponse<String> send(String method, String path, String body, Duration timeout, String contentType)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUri + path))
                .timeout(timeout);
        if (authHeader != null) {
            builder.header("Authorization", authHeader);
        }
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
        builder.method(method, publisher);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String loadMappingsJson() throws IOException {
        List<Path> candidates = List.of(
                Paths.get("backend/migrations/schema/04_elasticsearch_mappings.json"),
                Paths.get("migrations/schema/04_elasticsearch_mappings.json"),
                Paths.get("../schema/04_elasticsearch_mappings.json"),
                Paths.get("schema/04_elasticsearch_mappings.json")
        );
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return Files.readString(p, StandardCharsets.UTF_8);
            }
        }
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("04_elasticsearch_mappings.json")) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        throw new IOException("Elasticsearch mapping file not found: 04_elasticsearch_mappings.json");
    }

    private static String truncate(String s, int max) {
        return s == null ? "" : (s.length() <= max ? s : s.substring(0, max) + "...");
    }
}
