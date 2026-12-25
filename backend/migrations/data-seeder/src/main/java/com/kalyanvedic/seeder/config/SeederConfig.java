package com.kalyanvedic.seeder.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads configuration from (lowest to highest priority):
 * 1. classpath seeder.properties
 * 2. backend/.env (if present in working tree)
 * 3. OS environment variables
 * 4. Optional --config <file> properties file
 * 5. CLI arguments (--scale, --threads, --clean, etc.)
 */
public class SeederConfig {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z0-9_.-]+)(?::([^}]*))?}");

    public enum CleanMode {
        LOAD_ONLY,
        TRUNCATE_ALL
    }

    private double scale = 1.0;
    private int users = 50_000;
    private int services = 10_000;
    private int reviews = 180_000;
    private int audits = 455_000;
    private int bookings = 155_000;
    private int notifications = 295_000;

    private boolean usersOverridden = false;
    private boolean servicesOverridden = false;
    private boolean reviewsOverridden = false;
    private boolean auditsOverridden = false;
    private boolean bookingsOverridden = false;
    private boolean notificationsOverridden = false;

    private int mongoBatchSize = 5_000;
    private int postgresBatchSize = 25_000;
    private int elasticBatchSize = 2_500;
    private int threads = 4;
    private long seed = 20261206L;

    private boolean cleanBeforeSeed = false;
    private CleanMode cleanMode = CleanMode.LOAD_ONLY;
    private boolean deferIndexes = true;
    private Set<String> targets = new LinkedHashSet<>(List.of("postgres", "mongo", "elastic"));
    private boolean verifyAfterSeed = true;
    private boolean verifyOnly = false;
    private boolean cleanOnly = false;
    private String testPassword = "Password@123";
    private Path reportDir = Paths.get("reports");

    private String postgresUrl = "jdbc:postgresql://localhost:5432/kalyan_vedic_bookings";
    private String postgresUser = "postgres";
    private String postgresPassword = "postgres";

    private String mongoUri = "mongodb://localhost:27017/kalyan-vedic";
    private String mongoDatabase = "kalyan-vedic";

    private String elasticUri = "http://localhost:9200";
    private String elasticUsername = "elastic";
    private String elasticPassword = "";
    private String elasticToken = "";

    public static SeederConfig load(String[] args) throws IOException {
        Map<String, String> envMap = new HashMap<>(System.getenv());
        loadDotEnvIfPresent(envMap);

        Properties props = new Properties();
        try (InputStream is = SeederConfig.class.getClassLoader().getResourceAsStream("seeder.properties")) {
            if (is != null) {
                props.load(is);
            }
        }

        String customConfigPath = findArgValue(args, "--config");
        if (customConfigPath != null) {
            Path p = Paths.get(customConfigPath);
            if (!Files.exists(p)) {
                throw new IllegalArgumentException("Config file not found: " + p.toAbsolutePath());
            }
            try (InputStream is = Files.newInputStream(p)) {
                props.load(is);
            }
        }

        SeederConfig cfg = new SeederConfig();
        cfg.applyProperties(props, envMap);
        cfg.applyCliArgs(args);
        cfg.resolveReportDir();
        return cfg;
    }

    private static String findArgValue(String[] args, String flag) {
        for (int i = 0; i < args.length - 1; i++) {
            if (flag.equalsIgnoreCase(args[i])) {
                return args[i + 1];
            }
        }
        return null;
    }

    private static void loadDotEnvIfPresent(Map<String, String> envMap) {
        List<Path> candidates = List.of(
                Paths.get(".env"),
                Paths.get("../.env"),
                Paths.get("../../.env"),
                Paths.get("backend/.env")
        );
        for (Path path : candidates) {
            if (Files.isRegularFile(path)) {
                try {
                    for (String rawLine : Files.readAllLines(path)) {
                        String line = rawLine.trim();
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        int eq = line.indexOf('=');
                        if (eq > 0) {
                            String key = line.substring(0, eq).trim();
                            String val = line.substring(eq + 1).trim();
                            if ((val.startsWith("\"") && val.endsWith("\""))
                                    || (val.startsWith("'") && val.endsWith("'"))) {
                                val = val.substring(1, val.length() - 1);
                            }
                            // Real OS environment variables win over .env
                            envMap.putIfAbsent(key, val);
                        }
                    }
                    return;
                } catch (IOException ignored) {
                    // Non-fatal fallback
                }
            }
        }
    }

    private void applyProperties(Properties props, Map<String, String> envMap) {
        this.scale = parseDouble(resolve(props.getProperty("seeder.scale"), envMap), this.scale);
        this.users = parseInt(resolve(props.getProperty("seeder.counts.users"), envMap), this.users);
        this.services = parseInt(resolve(props.getProperty("seeder.counts.services"), envMap), this.services);
        this.reviews = parseInt(resolve(props.getProperty("seeder.counts.reviews"), envMap), this.reviews);
        this.audits = parseInt(resolve(props.getProperty("seeder.counts.audits"), envMap), this.audits);
        this.bookings = parseInt(resolve(props.getProperty("seeder.counts.bookings"), envMap), this.bookings);
        this.notifications = parseInt(resolve(props.getProperty("seeder.counts.notifications"), envMap), this.notifications);

        this.mongoBatchSize = parseInt(resolve(props.getProperty("seeder.batch.mongo"), envMap), this.mongoBatchSize);
        this.postgresBatchSize = parseInt(resolve(props.getProperty("seeder.batch.postgres"), envMap), this.postgresBatchSize);
        this.elasticBatchSize = parseInt(resolve(props.getProperty("seeder.batch.elastic"), envMap), this.elasticBatchSize);
        this.threads = Math.max(1, parseInt(resolve(props.getProperty("seeder.threads"), envMap), this.threads));
        this.seed = parseLong(resolve(props.getProperty("seeder.seed"), envMap), this.seed);

        this.cleanBeforeSeed = parseBoolean(resolve(props.getProperty("seeder.cleanBeforeSeed"), envMap), this.cleanBeforeSeed);
        String modeStr = resolve(props.getProperty("seeder.cleanMode"), envMap);
        if (modeStr != null && !modeStr.isBlank()) {
            this.cleanMode = CleanMode.valueOf(modeStr.trim().toUpperCase(Locale.ROOT));
        }
        this.deferIndexes = parseBoolean(resolve(props.getProperty("seeder.deferIndexes"), envMap), this.deferIndexes);
        String targetsStr = resolve(props.getProperty("seeder.targets"), envMap);
        if (targetsStr != null && !targetsStr.isBlank()) {
            this.targets = parseTargets(targetsStr);
        }
        this.verifyAfterSeed = parseBoolean(resolve(props.getProperty("seeder.verifyAfterSeed"), envMap), this.verifyAfterSeed);

        String pw = resolve(props.getProperty("seeder.testPassword"), envMap);
        if (pw != null && !pw.isBlank()) {
            this.testPassword = pw;
        }

        this.postgresUrl = nonBlankOr(resolve(props.getProperty("seeder.postgres.url"), envMap), this.postgresUrl);
        this.postgresUser = nonBlankOr(resolve(props.getProperty("seeder.postgres.user"), envMap), this.postgresUser);
        this.postgresPassword = nonNullOr(resolve(props.getProperty("seeder.postgres.password"), envMap), this.postgresPassword);

        this.mongoUri = nonBlankOr(resolve(props.getProperty("seeder.mongo.uri"), envMap), this.mongoUri);
        this.mongoDatabase = nonBlankOr(resolve(props.getProperty("seeder.mongo.database"), envMap), this.mongoDatabase);

        this.elasticUri = nonBlankOr(resolve(props.getProperty("seeder.elastic.uri"), envMap), this.elasticUri);
        this.elasticUsername = nonNullOr(resolve(props.getProperty("seeder.elastic.username"), envMap), this.elasticUsername);
        this.elasticPassword = nonNullOr(resolve(props.getProperty("seeder.elastic.password"), envMap), this.elasticPassword);
        this.elasticToken = nonNullOr(resolve(props.getProperty("seeder.elastic.token"), envMap), this.elasticToken);
    }

    private void applyCliArgs(String[] args) {
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--scale" -> this.scale = Double.parseDouble(nextArg(args, ++i, arg));
                case "--users" -> {
                    this.users = Integer.parseInt(nextArg(args, ++i, arg));
                    this.usersOverridden = true;
                }
                case "--services" -> {
                    this.services = Integer.parseInt(nextArg(args, ++i, arg));
                    this.servicesOverridden = true;
                }
                case "--reviews" -> {
                    this.reviews = Integer.parseInt(nextArg(args, ++i, arg));
                    this.reviewsOverridden = true;
                }
                case "--audits" -> {
                    this.audits = Integer.parseInt(nextArg(args, ++i, arg));
                    this.auditsOverridden = true;
                }
                case "--bookings" -> {
                    this.bookings = Integer.parseInt(nextArg(args, ++i, arg));
                    this.bookingsOverridden = true;
                }
                case "--notifications" -> {
                    this.notifications = Integer.parseInt(nextArg(args, ++i, arg));
                    this.notificationsOverridden = true;
                }
                case "--batch-mongo" -> this.mongoBatchSize = Integer.parseInt(nextArg(args, ++i, arg));
                case "--batch-postgres" -> this.postgresBatchSize = Integer.parseInt(nextArg(args, ++i, arg));
                case "--batch-elastic" -> this.elasticBatchSize = Integer.parseInt(nextArg(args, ++i, arg));
                case "--batch-size" -> {
                    int b = Integer.parseInt(nextArg(args, ++i, arg));
                    this.mongoBatchSize = b;
                    this.postgresBatchSize = b;
                    this.elasticBatchSize = Math.min(b, 5000);
                }
                case "--threads" -> this.threads = Math.max(1, Integer.parseInt(nextArg(args, ++i, arg)));
                case "--seed" -> this.seed = Long.parseLong(nextArg(args, ++i, arg));
                case "--clean" -> this.cleanBeforeSeed = true;
                case "--no-clean" -> this.cleanBeforeSeed = false;
                case "--clean-mode" -> this.cleanMode = CleanMode.valueOf(nextArg(args, ++i, arg).trim().toUpperCase(Locale.ROOT));
                case "--defer-indexes" -> this.deferIndexes = Boolean.parseBoolean(nextArg(args, ++i, arg));
                case "--targets" -> this.targets = parseTargets(nextArg(args, ++i, arg));
                case "--verify-only" -> this.verifyOnly = true;
                case "--clean-only" -> {
                    this.cleanOnly = true;
                    this.cleanBeforeSeed = true;
                }
                case "--no-verify" -> this.verifyAfterSeed = false;
                case "--report-dir" -> this.reportDir = Paths.get(nextArg(args, ++i, arg));
                case "--pg-url" -> this.postgresUrl = nextArg(args, ++i, arg);
                case "--pg-user" -> this.postgresUser = nextArg(args, ++i, arg);
                case "--pg-password" -> this.postgresPassword = nextArg(args, ++i, arg);
                case "--mongo-uri" -> this.mongoUri = nextArg(args, ++i, arg);
                case "--mongo-db" -> this.mongoDatabase = nextArg(args, ++i, arg);
                case "--elastic-uri" -> this.elasticUri = nextArg(args, ++i, arg);
                case "--config" -> ++i; // Already handled
                case "--help", "-h" -> {
                    printUsage();
                    System.exit(0);
                }
                default -> throw new IllegalArgumentException("Unknown CLI argument: " + arg);
            }
        }
    }

    private void resolveReportDir() {
        if (!this.reportDir.isAbsolute()) {
            Path migrationsDir = Paths.get("backend/migrations");
            if (Files.isDirectory(migrationsDir)) {
                this.reportDir = migrationsDir.resolve(this.reportDir);
            } else if (Files.isDirectory(Paths.get("../reports")) || Files.exists(Paths.get("../01_postgres_seed_bookings.sql"))) {
                this.reportDir = Paths.get("..").resolve(this.reportDir).normalize();
            }
        }
    }

    private static String nextArg(String[] args, int idx, String flag) {
        if (idx >= args.length) {
            throw new IllegalArgumentException("Missing value for argument: " + flag);
        }
        return args[idx];
    }

    private static Set<String> parseTargets(String raw) {
        Set<String> set = new LinkedHashSet<>();
        for (String token : raw.split(",")) {
            String t = token.trim().toLowerCase(Locale.ROOT);
            if (!t.isEmpty()) {
                if (!t.equals("postgres") && !t.equals("mongo") && !t.equals("elastic")) {
                    throw new IllegalArgumentException("Invalid target '" + t + "'. Allowed: postgres,mongo,elastic");
                }
                set.add(t);
            }
        }
        return set;
    }

    private static String resolve(String raw, Map<String, String> envMap) {
        if (raw == null) {
            return null;
        }
        Matcher m = PLACEHOLDER_PATTERN.matcher(raw.trim());
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String varName = m.group(1);
            String defVal = m.group(2) != null ? m.group(2) : "";
            String resolved = envMap.get(varName);
            if (resolved == null || resolved.isEmpty()) {
                resolved = defVal;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(resolved));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static int parseInt(String v, int fallback) {
        return (v == null || v.isBlank()) ? fallback : Integer.parseInt(v.trim());
    }

    private static long parseLong(String v, long fallback) {
        return (v == null || v.isBlank()) ? fallback : Long.parseLong(v.trim());
    }

    private static double parseDouble(String v, double fallback) {
        return (v == null || v.isBlank()) ? fallback : Double.parseDouble(v.trim());
    }

    private static boolean parseBoolean(String v, boolean fallback) {
        return (v == null || v.isBlank()) ? fallback : Boolean.parseBoolean(v.trim());
    }

    private static String nonBlankOr(String v, String fallback) {
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }

    private static String nonNullOr(String v, String fallback) {
        return v == null ? fallback : v.trim();
    }

    public static void printUsage() {
        System.out.println("""
                Kalyan Vedic 1M Load-Test Data Seeder
                Usage:
                  java -jar kalyan-vedic-seeder.jar [options]

                Options:
                  --scale <double>          Global count multiplier (default: 1.0 -> ~1M Mongo + ~1M Postgres)
                  --users <int>             Explicit user count (overrides --scale)
                  --services <int>          Explicit service count (creates matching resources too)
                  --reviews <int>           Explicit review count
                  --audits <int>            Explicit audit event count
                  --bookings <int>          Explicit booking count (derives schedules, slots, addons, payments, refunds, outbox)
                  --notifications <int>     Explicit notification count
                  --batch-mongo <int>       MongoDB bulk batch size (default: 5000)
                  --batch-postgres <int>    PostgreSQL COPY batch size (default: 25000)
                  --batch-elastic <int>     Elasticsearch _bulk batch size (default: 2500)
                  --batch-size <int>        Set uniform batch size across stores
                  --threads <int>           Parallel worker threads (default: 4)
                  --seed <long>             Deterministic PRNG seed (default: 20261206)
                  --clean                   Delete prior *-load-* test records before seeding
                  --no-clean                Skip cleanup (idempotent resume mode)
                  --clean-mode <mode>       LOAD_ONLY (default) | TRUNCATE_ALL
                  --defer-indexes <bool>    Drop/defer secondary indexes during load (default: true)
                  --targets <list>          Comma-separated: postgres,mongo,elastic (default: all)
                  --verify-only             Run verification checks without inserting data
                  --clean-only              Delete load-test records without inserting new records
                  --no-verify               Skip post-load verification
                  --config <path>           Custom .properties file
                  --report-dir <path>       Output directory for verification report
                """);
    }

    public double getScale() { return scale; }
    public int getUsers() { return usersOverridden ? users : Math.max(10, (int) Math.round(users * scale)); }
    public int getServices() { return servicesOverridden ? services : Math.max(4, (int) Math.round(services * scale)); }
    public int getReviews() { return reviewsOverridden ? reviews : Math.max(0, (int) Math.round(reviews * scale)); }
    public int getAudits() { return auditsOverridden ? audits : Math.max(0, (int) Math.round(audits * scale)); }
    public int getBookings() { return bookingsOverridden ? bookings : Math.max(0, (int) Math.round(bookings * scale)); }
    public int getNotifications() { return notificationsOverridden ? notifications : Math.max(0, (int) Math.round(notifications * scale)); }

    public int getMongoBatchSize() { return mongoBatchSize; }
    public int getPostgresBatchSize() { return postgresBatchSize; }
    public int getElasticBatchSize() { return elasticBatchSize; }
    public int getThreads() { return threads; }
    public long getSeed() { return seed; }
    public boolean isCleanBeforeSeed() { return cleanBeforeSeed; }
    public CleanMode getCleanMode() { return cleanMode; }
    public boolean isDeferIndexes() { return deferIndexes; }
    public Set<String> getTargets() { return targets; }
    public boolean isVerifyAfterSeed() { return verifyAfterSeed; }
    public boolean isVerifyOnly() { return verifyOnly; }
    public boolean isCleanOnly() { return cleanOnly; }
    public String getTestPassword() { return testPassword; }
    public Path getReportDir() { return reportDir; }

    public String getPostgresUrl() { return postgresUrl; }
    public String getPostgresUser() { return postgresUser; }
    public String getPostgresPassword() { return postgresPassword; }
    public String getMongoUri() { return mongoUri; }
    public String getMongoDatabase() { return mongoDatabase; }
    public String getElasticUri() { return elasticUri; }
    public String getElasticUsername() { return elasticUsername; }
    public String getElasticPassword() { return elasticPassword; }
    public String getElasticToken() { return elasticToken; }
}
