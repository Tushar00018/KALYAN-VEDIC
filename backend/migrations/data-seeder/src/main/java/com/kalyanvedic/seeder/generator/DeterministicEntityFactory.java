package com.kalyanvedic.seeder.generator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.kalyanvedic.seeder.model.SeedPlan;
import org.bson.Document;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Stateless, thread-safe deterministic factory generating domain-valid records for
 * MongoDB, PostgreSQL, and Elasticsearch with strict cross-database referential consistency.
 */
public class DeterministicEntityFactory {

    private static final BigDecimal TAX_RATE = new BigDecimal("0.18");
    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private static final String[] SERVICE_STATUSES = {"ACTIVE", "MAINTENANCE", "PAUSED", "BLOCKED", "DELETED"};
    private static final String[] ADDON_TYPES = {"CATERING", "DECORATION", "MUSIC", "PHOTOSHOOT"};
    private static final String[] EVENT_TYPES = {
            "WEDDING", "NAMING_CEREMONY", "ENGAGEMENT", "RECEPTION",
            "BIRTHDAY", "CORPORATE_EVENT", "CULTURAL_PROGRAM", "OTHER"
    };
    private static final String[] AUDIT_TYPES = {"SERVICE_VIEW", "CART_VIEW", "LOGIN", "LOGOUT"};
    private static final LocalTime[] SLOT_STARTS = {LocalTime.of(8, 0), LocalTime.of(13, 0), LocalTime.of(18, 0)};
    private static final LocalTime[] SLOT_ENDS = {LocalTime.of(12, 0), LocalTime.of(17, 0), LocalTime.of(22, 0)};

    private static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final SeedPlan plan;
    private final String encodedPasswordHash;
    private final Instant anchorInstant;
    private final LocalDate anchorDate;
    private final int activeCustomerStart;
    private final int activeCustomerSpan;
    private final int activeVenueCount;
    private final int activeAddonCount;

    public DeterministicEntityFactory(SeedPlan plan, String rawTestPassword) {
        this.plan = plan;
        this.encodedPasswordHash = new BCryptPasswordEncoder(10).encode(rawTestPassword);
        // Fixed hour-truncated anchor keeps timestamps realistic and reproducible within a run
        this.anchorInstant = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        this.anchorDate = LocalDate.ofInstant(this.anchorInstant, ZoneOffset.UTC);
        this.activeCustomerStart = plan.adminCount() + plan.providerCount();
        // First ~94% of customers are ACTIVE; bookings reference active customers cleanly
        this.activeCustomerSpan = Math.max(1, (int) Math.floor(plan.customerCount() * 0.94));
        // Keep ~88% of venues and add-ons ACTIVE for bookings/reviews realism
        this.activeVenueCount = Math.max(1, (int) Math.floor(plan.venueCount() * 0.88));
        this.activeAddonCount = Math.max(1, (int) Math.floor(plan.addonServiceCount() * 0.88));
    }

    public record UserInfo(
            String id,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String mobile,
            String userType,
            String status,
            String address,
            String profile,
            boolean emailVerified,
            boolean mobileVerified,
            Instant createdAt
    ) {}

    public record ServiceInfo(
            String id,
            String resourceId,
            String ownerId,
            String serviceName,
            String serviceType,
            String status,
            int minCapacity,
            int maxCapacity,
            String description,
            float price,
            String priceUnit,
            String address,
            String city,
            float latitude,
            float longitude,
            List<String> facilities,
            List<String> images,
            Map<String, Object> data,
            double averageRating,
            int reviewCount,
            Instant createdAt
    ) {}

    public record ScheduleInfo(
            String id,
            String hallId,
            LocalDate eventDate
    ) {}

    public record BookingAddonRow(
            String id,
            String bookingId,
            String serviceId,
            String serviceName,
            String serviceType,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice
    ) {}

    public record OutboxRow(
            String id,
            String aggregateType,
            String aggregateId,
            String eventType,
            String payload,
            String status,
            int retryCount,
            Instant createdAt,
            Instant publishedAt
    ) {}

    public record RefundRow(
            String id,
            String bookingId,
            String paymentId,
            String userId,
            String gatewayRefundId,
            BigDecimal amount,
            String reason,
            String status,
            Instant createdAt
    ) {}

    public record PaymentRow(
            String id,
            String bookingId,
            String userId,
            String gatewayProvider,
            String gatewayOrderId,
            String gatewayPaymentId,
            String gatewaySignature,
            BigDecimal amount,
            String currency,
            String status,
            String idempotencyKey,
            String failureReason,
            long version,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record BookingAggregate(
            String bookingId,
            String bookingReference,
            String userId,
            String userEmail,
            String userName,
            String hallId,
            String hallName,
            String hallAddress,
            String eventType,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            int guestCount,
            String status,
            BigDecimal baseHallAmount,
            BigDecimal addonsAmount,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            String currency,
            String idempotencyKey,
            Instant expiresAt,
            String contactName,
            String contactPhone,
            String contactEmail,
            String notes,
            String cancellationReason,
            Instant cancelledAt,
            long version,
            Instant createdAt,
            Instant updatedAt,
            String slotId,
            String slotStatus,
            List<BookingAddonRow> addons,
            PaymentRow payment,
            RefundRow refund,
            List<OutboxRow> outboxEvents
    ) {}

    // -------------------------------------------------------------------------
    // 1. Deterministic IDs
    // -------------------------------------------------------------------------

    public static String userId(int idx) {
        return String.format("usr-load-%07d", idx);
    }

    public static String resourceId(int serviceIdx) {
        return String.format("res-load-%07d", serviceIdx);
    }

    public static String serviceId(int serviceIdx) {
        return String.format("srv-load-%07d", serviceIdx);
    }

    public static String reviewId(int reviewIdx) {
        return String.format("rev-load-%07d", reviewIdx);
    }

    public static String auditId(int auditIdx) {
        return String.format("aud-load-%07d", auditIdx);
    }

    public static String notificationId(int notificationIdx) {
        return String.format("ntf-load-%07d", notificationIdx);
    }

    public static String deterministicUuid(String kind, long idx) {
        return UUID.nameUUIDFromBytes((kind + ":" + idx).getBytes(StandardCharsets.UTF_8)).toString();
    }

    // -------------------------------------------------------------------------
    // 2. User Generator (auth-service: 'user')
    // -------------------------------------------------------------------------

    public UserInfo buildUserInfo(int idx) {
        long s = plan.seed();
        String userType;
        String emailPrefix;
        String status;
        if (idx < plan.adminCount()) {
            userType = "ADMIN";
            emailPrefix = "admin";
            status = "ACTIVE";
        } else if (idx < activeCustomerStart) {
            userType = "PROVIDER";
            emailPrefix = "provider";
            int provOffset = idx - plan.adminCount();
            status = (provOffset < (int) Math.floor(plan.providerCount() * 0.96)) ? "ACTIVE" : "BLOCKED";
        } else {
            userType = "USER";
            emailPrefix = "customer";
            int custOffset = idx - activeCustomerStart;
            if (custOffset < activeCustomerSpan) {
                status = "ACTIVE";
            } else {
                int tail = (int) DeterministicRandom.mix64(s, 11L, idx) & 3;
                status = (tail == 0) ? "DELETED" : "BLOCKED";
            }
        }

        String first = DeterministicRandom.pick(s, 1L, idx, DeterministicRandom.FIRST_NAMES);
        String last = DeterministicRandom.pick(s, 2L, idx, DeterministicRandom.LAST_NAMES);
        String email = String.format("%s.%07d@loadtest.kalyanvedic.com", emailPrefix, idx);
        String mobile = String.format("+91%010d", 6000000000L + idx);
        var geo = DeterministicRandom.pick(s, 3L, idx, DeterministicRandom.CITIES);
        String locality = DeterministicRandom.pick(s, 4L, idx, geo.localities());
        String street = DeterministicRandom.pick(s, 5L, idx, DeterministicRandom.STREET_NAMES);
        String address = (10 + (idx % 890)) + " " + street + ", " + locality + ", " + geo.city() + ", " + geo.state();
        String profile = DeterministicRandom.pick(s, 6L, idx, DeterministicRandom.AVATAR_IMAGES);

        long ageDays = DeterministicRandom.nextInt(s, 7L, idx, 1, 730);
        Instant createdAt = anchorInstant.minus(Duration.ofDays(ageDays));

        return new UserInfo(
                userId(idx),
                first,
                last,
                first + " " + last,
                email,
                mobile,
                userType,
                status,
                address,
                profile,
                true,
                idx % 10 != 9,
                createdAt
        );
    }

    public Document buildUserDocument(int idx) {
        UserInfo u = buildUserInfo(idx);
        return new Document("_id", u.id())
                .append("firstName", u.firstName())
                .append("lastName", u.lastName())
                .append("password", encodedPasswordHash)
                .append("email", u.email())
                .append("mobile", u.mobile())
                .append("isMobileVerified", u.mobileVerified())
                .append("isEmailVerified", u.emailVerified())
                .append("type", u.userType())
                .append("profile", u.profile())
                .append("status", u.status())
                .append("address", u.address())
                .append("createdAt", Date.from(u.createdAt()))
                .append("updatedAt", Date.from(u.createdAt()));
    }

    // -------------------------------------------------------------------------
    // 3. Resource & Service Generator (service-management: 'resource', 'service')
    // -------------------------------------------------------------------------

    public ServiceInfo buildServiceInfo(int serviceIdx, boolean includeReviewStats) {
        long s = plan.seed();
        boolean isVenue = serviceIdx < plan.venueCount();
        String serviceType;
        String status;
        int minCap;
        int maxCap;
        float price;
        String priceUnit;
        String name;
        String description;
        List<String> images;
        List<String> facilities;
        Map<String, Object> extraData = new LinkedHashMap<>();

        var geo = DeterministicRandom.pick(s, 21L, serviceIdx, DeterministicRandom.CITIES);
        String locality = DeterministicRandom.pick(s, 22L, serviceIdx, geo.localities());
        String street = DeterministicRandom.pick(s, 23L, serviceIdx, DeterministicRandom.STREET_NAMES);
        String address = (10 + (serviceIdx % 450)) + " " + street + ", " + locality;

        if (isVenue) {
            if (serviceIdx < activeVenueCount) {
                status = "ACTIVE";
            } else {
                status = SERVICE_STATUSES[1 + DeterministicRandom.pickIndex(s, 24L, serviceIdx, SERVICE_STATUSES.length - 1)];
            }
            int typeRoll = DeterministicRandom.pickIndex(s, 25L, serviceIdx, 100);
            if (typeRoll < 45) {
                serviceType = "MINI_HALL";
                minCap = 25 + DeterministicRandom.nextInt(s, 26L, serviceIdx, 0, 25);
                maxCap = 100 + DeterministicRandom.nextInt(s, 27L, serviceIdx, 0, 100);
                price = 1800f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 24) * 100f;
            } else if (typeRoll < 82) {
                serviceType = "MEDIUM_HALL";
                minCap = 80 + DeterministicRandom.nextInt(s, 26L, serviceIdx, 0, 60);
                maxCap = 300 + DeterministicRandom.nextInt(s, 27L, serviceIdx, 0, 250);
                price = 4200f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 32) * 100f;
            } else {
                serviceType = "LARGE_HALL";
                minCap = 200 + DeterministicRandom.nextInt(s, 26L, serviceIdx, 0, 150);
                maxCap = 700 + DeterministicRandom.nextInt(s, 27L, serviceIdx, 0, 1500);
                price = 7500f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 95) * 100f;
            }
            priceUnit = "PER_HOUR";
            String prefix = DeterministicRandom.pick(s, 29L, serviceIdx, DeterministicRandom.PROVIDER_PREFIXES);
            String suffix = DeterministicRandom.pick(s, 30L, serviceIdx, DeterministicRandom.HALL_SUFFIXES);
            name = String.format("%s %s - %s #%04d", prefix, suffix, locality, serviceIdx);
            description = "Traditional Vedic convention hall in " + locality + ", " + geo.city()
                    + " equipped for weddings, engagements, naming ceremonies, and cultural gatherings.";

            images = pickUniqueUrls(s, serviceIdx, DeterministicRandom.HALL_IMAGES, 3);
            facilities = pickUniqueSubset(s, 31L, serviceIdx, DeterministicRandom.HALL_FACILITIES, 5);
            extraData.put("depositRequired", (int) (price * 3));
            extraData.put("curfewTime", (typeRoll < 45) ? "22:00" : "23:30");
            extraData.put("liquorAllowed", false);
        } else {
            int addonIdx = serviceIdx - plan.venueCount();
            if (addonIdx < activeAddonCount) {
                status = "ACTIVE";
            } else {
                status = SERVICE_STATUSES[1 + DeterministicRandom.pickIndex(s, 24L, serviceIdx, SERVICE_STATUSES.length - 1)];
            }
            int typeRoll = DeterministicRandom.pickIndex(s, 25L, serviceIdx, 100);
            if (typeRoll < 34) {
                serviceType = "CATERING";
                minCap = 50;
                maxCap = 1500;
                price = 350f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 12) * 50f;
                priceUnit = "PER_PLATE";
                name = DeterministicRandom.pick(s, 29L, serviceIdx, DeterministicRandom.CATERING_NAMES)
                        + " (" + geo.city() + " #" + serviceIdx + ")";
                description = "Authentic pure vegetarian Sattvic event catering prepared fresh with traditional banana-leaf or buffet service.";
                images = pickUniqueUrls(s, serviceIdx, DeterministicRandom.CATERING_IMAGES, 2);
                extraData.put("cuisineType", "Sattvic South & North Indian");
            } else if (typeRoll < 62) {
                serviceType = "DECORATION";
                minCap = 1;
                maxCap = 1;
                price = 6000f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 30) * 1000f;
                priceUnit = "FLAT";
                name = DeterministicRandom.pick(s, 29L, serviceIdx, DeterministicRandom.DECOR_NAMES)
                        + " (" + geo.city() + " #" + serviceIdx + ")";
                description = "Handcrafted marigold, lotus, and jasmine floral mandapam styling with brass deepams and architectural mood lighting.";
                images = pickUniqueUrls(s, serviceIdx, DeterministicRandom.DECOR_IMAGES, 2);
                extraData.put("customThemes", true);
            } else if (typeRoll < 82) {
                serviceType = "MUSIC";
                minCap = 1;
                maxCap = 1;
                price = 5000f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 18) * 1000f;
                priceUnit = "PER_EVENT";
                name = DeterministicRandom.pick(s, 29L, serviceIdx, DeterministicRandom.MUSIC_NAMES)
                        + " (" + geo.city() + " #" + serviceIdx + ")";
                description = "Live auspicious Mangala Vadya musicians and classical acoustic ensembles timed to muhurtham rituals.";
                images = pickUniqueUrls(s, serviceIdx, DeterministicRandom.MUSIC_IMAGES, 2);
                extraData.put("durationHours", 4);
            } else {
                serviceType = "PHOTOSHOOT";
                minCap = 1;
                maxCap = 1;
                price = 15000f + DeterministicRandom.nextInt(s, 28L, serviceIdx, 0, 40) * 1000f;
                priceUnit = "PER_EVENT";
                name = DeterministicRandom.pick(s, 29L, serviceIdx, DeterministicRandom.PHOTO_NAMES)
                        + " (" + geo.city() + " #" + serviceIdx + ")";
                description = "Candid photography, 4K cinema film coverage, and traditional ceremony album storytelling.";
                images = pickUniqueUrls(s, serviceIdx, DeterministicRandom.PHOTO_IMAGES, 2);
                extraData.put("deliverables", "4K Highlight Reel + 350 Edited Photos");
            }
            facilities = pickUniqueSubset(s, 31L, serviceIdx, DeterministicRandom.ADDON_FACILITIES, 3);
        }

        // Only ACTIVE providers own active services cleanly
        int activeProvSpan = Math.max(1, (int) Math.floor(plan.providerCount() * 0.96));
        int ownerIdx = plan.adminCount() + (serviceIdx % activeProvSpan);

        float lat = (float) (geo.lat() + (DeterministicRandom.nextDouble01(s, 32L, serviceIdx) - 0.5) * 0.14);
        float lng = (float) (geo.lng() + (DeterministicRandom.nextDouble01(s, 33L, serviceIdx) - 0.5) * 0.14);
        Instant createdAt = anchorInstant.minus(Duration.ofDays(DeterministicRandom.nextInt(s, 34L, serviceIdx, 30, 720)));

        int revCount = 0;
        double avgRating = 0.0;
        if (includeReviewStats && plan.reviewCount() > 0) {
            long[] span = reviewRangeForService(serviceIdx);
            revCount = (int) span[1];
            if (revCount > 0) {
                long sum = 0;
                for (long r = span[0]; r < span[0] + revCount; r++) {
                    sum += reviewRatingFor((int) r);
                }
                avgRating = Math.round(((double) sum / revCount) * 10.0) / 10.0;
            }
        }

        return new ServiceInfo(
                serviceId(serviceIdx),
                resourceId(serviceIdx),
                userId(ownerIdx),
                name,
                serviceType,
                status,
                minCap,
                maxCap,
                description,
                price,
                priceUnit,
                address,
                geo.city(),
                lat,
                lng,
                facilities,
                images,
                extraData,
                avgRating,
                revCount,
                createdAt
        );
    }

    public Document buildResourceDocument(int serviceIdx) {
        ServiceInfo svc = buildServiceInfo(serviceIdx, false);
        return new Document("_id", svc.resourceId())
                .append("images", svc.images());
    }

    public Document buildServiceMongoDocument(ServiceInfo svc) {
        return new Document("_id", svc.id())
                .append("ownerId", svc.ownerId())
                .append("serviceName", svc.serviceName())
                .append("serviceType", svc.serviceType())
                .append("status", svc.status())
                .append("minCapacity", svc.minCapacity())
                .append("maxCapacity", svc.maxCapacity())
                .append("description", svc.description())
                .append("price", svc.price())
                .append("priceUnit", svc.priceUnit())
                .append("address", svc.address())
                .append("city", svc.city())
                .append("latitude", svc.latitude())
                .append("longitude", svc.longitude())
                .append("facilities", svc.facilities())
                .append("averageRating", svc.averageRating())
                .append("reviewCount", svc.reviewCount())
                // Spring Data MongoDB @DocumentReference stores target _id directly
                .append("resource", svc.resourceId())
                .append("data", new Document(svc.data()))
                .append("createdAt", Date.from(svc.createdAt()))
                .append("updatedAt", Date.from(svc.createdAt()));
    }

    public Map<String, Object> buildServiceElasticMap(ServiceInfo svc) {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("ownerId", svc.ownerId());
        doc.put("serviceName", svc.serviceName());
        doc.put("serviceType", svc.serviceType());
        doc.put("status", svc.status());
        doc.put("minCapacity", svc.minCapacity());
        doc.put("maxCapacity", svc.maxCapacity());
        doc.put("description", svc.description());
        doc.put("price", svc.price());
        doc.put("priceUnit", svc.priceUnit());
        doc.put("address", svc.address());
        doc.put("city", svc.city());
        doc.put("latitude", svc.latitude());
        doc.put("longitude", svc.longitude());
        doc.put("facilities", svc.facilities());
        doc.put("averageRating", svc.averageRating());
        doc.put("reviewCount", svc.reviewCount());
        doc.put("resource", Map.of("id", svc.resourceId(), "images", svc.images()));
        doc.put("data", svc.data());
        doc.put("createdAt", svc.createdAt().toString());
        doc.put("updatedAt", svc.createdAt().toString());
        return doc;
    }

    // -------------------------------------------------------------------------
    // 4. Review Generator & Exact Bijective Service Mapping
    // -------------------------------------------------------------------------

    /**
     * Returns {startReviewIndex, reviewCountForService} such that summing across all services
     * equals {@code plan.reviewCount()} exactly, with realistic pair variance.
     */
    public long[] reviewRangeForService(int serviceIdx) {
        int totalServices = plan.serviceCount();
        long totalReviews = plan.reviewCount();
        if (totalReviews <= 0 || serviceIdx < 0 || serviceIdx >= totalServices) {
            return new long[]{0L, 0L};
        }
        long base = totalReviews / totalServices;
        long rem = totalReviews % totalServices;

        long pairStart = (long) (serviceIdx / 2) * 2;
        long u0 = base + (pairStart < rem ? 1 : 0);
        if (pairStart + 1 >= totalServices) {
            long start = pairStart * base + Math.min(pairStart, rem);
            return new long[]{start, u0};
        }

        long u1 = base + (pairStart + 1 < rem ? 1 : 0);
        long pairTotal = u0 + u1;
        long pairUniformStart = pairStart * base + Math.min(pairStart, rem);

        int maxDelta = (int) Math.min(u0 / 2, u1 / 2);
        int delta = (maxDelta > 0)
                ? DeterministicRandom.nextInt(plan.seed(), 77L, pairStart / 2, -maxDelta, maxDelta)
                : 0;
        long c0 = u0 + delta;
        long c1 = pairTotal - c0;

        if ((serviceIdx & 1) == 0) {
            return new long[]{pairUniformStart, c0};
        }
        return new long[]{pairUniformStart + c0, c1};
    }

    public int serviceIndexForReview(long reviewIdx) {
        int totalServices = plan.serviceCount();
        long totalReviews = plan.reviewCount();
        long base = totalReviews / totalServices;
        long rem = totalReviews % totalServices;

        // Locate uniform service index in O(1), then resolve within its pair
        long approxSvc;
        long remBlock = rem * (base + 1);
        if (reviewIdx < remBlock) {
            approxSvc = reviewIdx / (base + 1);
        } else {
            approxSvc = rem + (reviewIdx - remBlock) / Math.max(1L, base);
        }
        if (approxSvc >= totalServices) {
            approxSvc = totalServices - 1;
        }
        int pairEven = (int) (approxSvc & ~1L);
        long[] r0 = reviewRangeForService(pairEven);
        if (reviewIdx < r0[0] + r0[1]) {
            return pairEven;
        }
        return Math.min(totalServices - 1, pairEven + 1);
    }

    private int reviewRatingFor(int reviewIdx) {
        int roll = DeterministicRandom.pickIndex(plan.seed(), 41L, reviewIdx, 100);
        if (roll < 52) return 5;
        if (roll < 82) return 4;
        if (roll < 93) return 3;
        if (roll < 97) return 2;
        return 1;
    }

    public Document buildReviewDocument(int reviewIdx) {
        long s = plan.seed();
        int serviceIdx = serviceIndexForReview(reviewIdx);
        int custIdx = activeCustomerStart + DeterministicRandom.pickIndex(s, 42L, reviewIdx, activeCustomerSpan);
        UserInfo user = buildUserInfo(custIdx);
        int rating = reviewRatingFor(reviewIdx);

        String message;
        if (rating >= 4) {
            message = DeterministicRandom.pick(s, 43L, reviewIdx, DeterministicRandom.REVIEW_POSITIVE);
        } else if (rating == 3) {
            message = DeterministicRandom.pick(s, 43L, reviewIdx, DeterministicRandom.REVIEW_NEUTRAL);
        } else {
            message = DeterministicRandom.pick(s, 43L, reviewIdx, DeterministicRandom.REVIEW_CRITICAL);
        }

        Instant createdAt = anchorInstant.minus(Duration.ofMinutes(
                DeterministicRandom.nextInt(s, 44L, reviewIdx, 60, 365 * 24 * 60)));

        return new Document("_id", reviewId(reviewIdx))
                .append("serviceId", serviceId(serviceIdx))
                .append("userId", user.id())
                .append("userName", user.fullName())
                .append("rating", rating)
                .append("message", message)
                .append("createdAt", Date.from(createdAt));
    }

    // -------------------------------------------------------------------------
    // 5. Audit Generator (MongoDB 'audit' + Elasticsearch 'audit')
    // -------------------------------------------------------------------------

    public record AuditPair(Document mongoDoc, String esId, Map<String, Object> esMap) {}

    public AuditPair buildAudit(int auditIdx) {
        long s = plan.seed();
        int roll = DeterministicRandom.pickIndex(s, 51L, auditIdx, 100);
        String type;
        if (roll < 60) type = AUDIT_TYPES[0];      // SERVICE_VIEW
        else if (roll < 75) type = AUDIT_TYPES[1]; // CART_VIEW
        else if (roll < 90) type = AUDIT_TYPES[2]; // LOGIN
        else type = AUDIT_TYPES[3];                // LOGOUT

        int userIdx = activeCustomerStart + DeterministicRandom.pickIndex(s, 52L, auditIdx, activeCustomerSpan);
        UserInfo user = buildUserInfo(userIdx);
        Instant ts = anchorInstant.minus(Duration.ofSeconds(
                DeterministicRandom.nextInt(s, 53L, auditIdx, 60, 180 * 86400)));

        Map<String, Object> mappedData = new LinkedHashMap<>();
        if ("SERVICE_VIEW".equals(type) || "CART_VIEW".equals(type)) {
            int svcIdx = DeterministicRandom.pickIndex(s, 54L, auditIdx, activeVenueCount);
            ServiceInfo svc = buildServiceInfo(svcIdx, false);
            mappedData.put("serviceId", svc.id());
            mappedData.put("serviceName", svc.serviceName());
            mappedData.put("serviceType", svc.serviceType());
            mappedData.put("city", svc.city());
        } else {
            mappedData.put("email", user.email());
            mappedData.put("userType", user.userType());
            mappedData.put("ip", String.format("103.%d.%d.%d",
                    10 + (auditIdx % 200), 1 + ((auditIdx / 200) % 240), 1 + (auditIdx % 250)));
        }

        String id = auditId(auditIdx);
        Document mongoDoc = new Document("_id", id)
                .append("userId", user.id())
                .append("mappedData", new Document(mappedData))
                .append("type", type)
                .append("createdDate", Date.from(ts))
                .append("updatedDate", Date.from(ts));

        Map<String, Object> esMap = new LinkedHashMap<>();
        esMap.put("userId", user.id());
        esMap.put("mappedData", mappedData);
        esMap.put("type", type);
        esMap.put("createdAt", ts.toString());
        esMap.put("updatedAt", ts.toString());

        return new AuditPair(mongoDoc, id, esMap);
    }

    // -------------------------------------------------------------------------
    // 6. Schedule, Booking, Slot, Addons, Payment, Refund & Outbox Generators
    // -------------------------------------------------------------------------

    public ScheduleInfo buildScheduleInfo(int scheduleIdx) {
        int hallIdx = scheduleIdx % activeVenueCount;
        int dayOffset = scheduleIdx / activeVenueCount;
        // Spread dates smoothly across [anchorDate - 180d, anchorDate + (daysSpan - 180)d]
        LocalDate eventDate = anchorDate.minusDays(180).plusDays(dayOffset);
        String hallId = serviceId(hallIdx);
        return new ScheduleInfo(hallId + "::" + eventDate, hallId, eventDate);
    }

    public List<BookingAggregate> buildBookingsForSchedule(int scheduleIdx) {
        int count = plan.bookingsInSchedule(scheduleIdx);
        if (count <= 0) {
            return List.of();
        }
        ScheduleInfo schedule = buildScheduleInfo(scheduleIdx);
        int hallIdx = scheduleIdx % activeVenueCount;
        ServiceInfo hall = buildServiceInfo(hallIdx, false);
        int firstBookingIdx = plan.bookingStartForSchedule(scheduleIdx);

        // Pick 1 or 2 strictly non-overlapping daily slots out of {0, 1, 2}
        int firstSlotChoice = DeterministicRandom.pickIndex(plan.seed(), 60L, scheduleIdx, 3);
        List<BookingAggregate> result = new ArrayList<>(count);
        for (int offset = 0; offset < count; offset++) {
            int bookingIdx = firstBookingIdx + offset;
            int slotChoice = (firstSlotChoice + offset) % 3;
            result.add(buildBookingAggregate(bookingIdx, schedule, hall, SLOT_STARTS[slotChoice], SLOT_ENDS[slotChoice]));
        }
        return result;
    }

    public BookingAggregate buildSingleBookingByIndex(int bookingIdx) {
        int scheduleIdx = plan.scheduleForBooking(bookingIdx);
        int startIdx = plan.bookingStartForSchedule(scheduleIdx);
        int offset = bookingIdx - startIdx;
        ScheduleInfo schedule = buildScheduleInfo(scheduleIdx);
        int hallIdx = scheduleIdx % activeVenueCount;
        ServiceInfo hall = buildServiceInfo(hallIdx, false);
        int firstSlotChoice = DeterministicRandom.pickIndex(plan.seed(), 60L, scheduleIdx, 3);
        int slotChoice = (firstSlotChoice + offset) % 3;
        return buildBookingAggregate(bookingIdx, schedule, hall, SLOT_STARTS[slotChoice], SLOT_ENDS[slotChoice]);
    }

    private BookingAggregate buildBookingAggregate(
            int bookingIdx,
            ScheduleInfo schedule,
            ServiceInfo hall,
            LocalTime startTime,
            LocalTime endTime
    ) {
        long s = plan.seed();
        int custIdx = activeCustomerStart + DeterministicRandom.pickIndex(s, 61L, bookingIdx, activeCustomerSpan);
        UserInfo customer = buildUserInfo(custIdx);

        String bookingId = deterministicUuid("bkg", bookingIdx);
        String bookingRef = String.format("KV-%s-%06X",
                schedule.eventDate().format(BASIC_DATE), bookingIdx & 0xFFFFFF);
        String eventType = DeterministicRandom.pick(s, 62L, bookingIdx, EVENT_TYPES);

        int guestCount = DeterministicRandom.nextInt(s, 63L, bookingIdx, hall.minCapacity(), hall.maxCapacity());
        String status = pickBookingStatus(s, bookingIdx);

        // Pricing consistent with BookingPricingCalculator (4h slot, 18% GST)
        BigDecimal hourlyRate = BigDecimal.valueOf(hall.price()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal baseAmount = hourlyRate.multiply(BigDecimal.valueOf(4)).setScale(2, RoundingMode.HALF_UP);

        List<BookingAddonRow> addons = buildAddonsForBooking(bookingIdx, bookingId, guestCount);
        BigDecimal addonsAmount = BigDecimal.ZERO;
        for (BookingAddonRow addon : addons) {
            addonsAmount = addonsAmount.add(addon.totalPrice());
        }
        BigDecimal subtotal = baseAmount.add(addonsAmount);
        BigDecimal taxAmount = subtotal.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        // Timestamps & expiry alignment
        Instant createdAt;
        Instant updatedAt;
        Instant expiresAt;
        Instant cancelledAt = null;
        String cancellationReason = null;

        if ("PENDING_PAYMENT".equals(status)) {
            createdAt = anchorInstant.minus(Duration.ofMinutes(DeterministicRandom.nextInt(s, 64L, bookingIdx, 1, 8)));
            updatedAt = createdAt;
            expiresAt = createdAt.plus(Duration.ofMinutes(15));
        } else {
            long ageHours = DeterministicRandom.nextInt(s, 64L, bookingIdx, 2, 180 * 24);
            createdAt = anchorInstant.minus(Duration.ofHours(ageHours));
            expiresAt = createdAt.plus(Duration.ofMinutes(15));
            updatedAt = createdAt.plus(Duration.ofMinutes(3));
            if ("CANCELLED".equals(status) || "REFUNDED".equals(status) || "REFUND_INITIATED".equals(status)) {
                cancelledAt = createdAt.plus(Duration.ofHours(1));
                updatedAt = cancelledAt;
                cancellationReason = DeterministicRandom.pick(s, 65L, bookingIdx, DeterministicRandom.CANCELLATION_REASONS);
            }
        }

        String slotStatus = switch (status) {
            case "CONFIRMED" -> "BOOKED";
            case "PENDING_PAYMENT" -> "HELD";
            case "PAYMENT_FAILED" -> expiresAt.isAfter(anchorInstant) ? "HELD" : "RELEASED";
            default -> "RELEASED";
        };

        String idempotencyKey = "idem-load-" + bookingId;
        String slotId = deterministicUuid("slot", bookingIdx);

        // Payment 1:1 per booking (matches BookingService.createBooking)
        PaymentRow payment = buildPaymentForBooking(bookingIdx, bookingId, customer.id(), totalAmount, status, idempotencyKey, createdAt, updatedAt);

        // Refund for REFUNDED or REFUND_INITIATED
        RefundRow refund = null;
        if ("REFUNDED".equals(status) || "REFUND_INITIATED".equals(status)) {
            BigDecimal refundAmt = (bookingIdx % 4 == 0)
                    ? totalAmount.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP)
                    : totalAmount;
            refund = new RefundRow(
                    deterministicUuid("ref", bookingIdx),
                    bookingId,
                    payment.id(),
                    customer.id(),
                    "REFUNDED".equals(status) ? String.format("rfnd_load_%08d", bookingIdx) : null,
                    refundAmt,
                    cancellationReason,
                    "REFUNDED".equals(status) ? "PROCESSED" : "PENDING",
                    cancelledAt
            );
        }

        List<OutboxRow> outboxEvents = buildOutboxForBooking(
                bookingIdx, bookingId, bookingRef, customer, hall,
                schedule.eventDate(), startTime, endTime, totalAmount,
                refund != null ? refund.amount() : BigDecimal.ZERO,
                status, cancellationReason, payment.failureReason(), createdAt, updatedAt
        );

        String notes = "Traditional " + eventType.toLowerCase(Locale.ROOT).replace('_', ' ')
                + " setup for " + guestCount + " guests.";

        return new BookingAggregate(
                bookingId, bookingRef, customer.id(), customer.email(), customer.fullName(),
                hall.id(), hall.serviceName(), hall.address() + ", " + hall.city(),
                eventType, schedule.eventDate(), startTime, endTime, guestCount, status,
                baseAmount, addonsAmount, taxAmount, totalAmount, "INR",
                idempotencyKey, expiresAt,
                customer.fullName(), customer.mobile(), customer.email(),
                notes, cancellationReason, cancelledAt, 0L, createdAt, updatedAt,
                slotId, slotStatus, addons, payment, refund, outboxEvents
        );
    }

    private String pickBookingStatus(long seed, int bookingIdx) {
        int roll = DeterministicRandom.pickIndex(seed, 66L, bookingIdx, 100);
        if (roll < 62) return "CONFIRMED";
        if (roll < 72) return "CANCELLED";
        if (roll < 80) return "REFUNDED";
        if (roll < 90) return "EXPIRED";
        if (roll < 94) return "PENDING_PAYMENT";
        if (roll < 98) return "PAYMENT_FAILED";
        return "REFUND_INITIATED";
    }

    private List<BookingAddonRow> buildAddonsForBooking(int bookingIdx, String bookingId, int guestCount) {
        long s = plan.seed();
        int roll = DeterministicRandom.pickIndex(s, 70L, bookingIdx, 100);
        int addonCount = (roll < 30) ? 0 : (roll < 75 ? 1 : 2);
        if (addonCount == 0 || plan.addonServiceCount() <= 0) {
            return List.of();
        }
        List<BookingAddonRow> items = new ArrayList<>(addonCount);
        int firstOffset = DeterministicRandom.pickIndex(s, 71L, bookingIdx, activeAddonCount);
        for (int i = 0; i < addonCount; i++) {
            int offset = (firstOffset + i) % activeAddonCount;
            if (i > 0 && offset == firstOffset && activeAddonCount == 1) {
                break;
            }
            int svcIdx = plan.venueCount() + offset;
            ServiceInfo svc = buildServiceInfo(svcIdx, false);
            int qty = "CATERING".equals(svc.serviceType()) ? Math.min(Math.max(50, guestCount), 400) : 1;
            BigDecimal unitPrice = BigDecimal.valueOf(svc.price()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            items.add(new BookingAddonRow(
                    deterministicUuid("addon", bookingIdx * 4L + i),
                    bookingId,
                    svc.id(),
                    svc.serviceName(),
                    svc.serviceType(),
                    qty,
                    unitPrice,
                    totalPrice
            ));
        }
        return items;
    }

    private PaymentRow buildPaymentForBooking(
            int bookingIdx,
            String bookingId,
            String userId,
            BigDecimal amount,
            String bookingStatus,
            String bookingIdemKey,
            Instant createdAt,
            Instant updatedAt
    ) {
        String provider = (bookingIdx % 5 == 0) ? "RAZORPAY" : "SANDBOX";
        String paymentStatus = switch (bookingStatus) {
            case "CONFIRMED", "REFUNDED", "REFUND_INITIATED" -> "CAPTURED";
            case "PAYMENT_FAILED" -> "FAILED";
            case "CANCELLED" -> (bookingIdx % 2 == 0) ? "CAPTURED" : "CREATED";
            default -> "CREATED";
        };
        String orderId = String.format("order_load_%s_%08d", provider.toLowerCase(Locale.ROOT), bookingIdx);
        String gatewayPayId = "CAPTURED".equals(paymentStatus) || "FAILED".equals(paymentStatus)
                ? String.format("pay_load_%08d", bookingIdx) : null;
        String sig = "CAPTURED".equals(paymentStatus)
                ? String.format("sig_load_%08x", DeterministicRandom.mix64(plan.seed(), 81L, bookingIdx)) : null;
        String failReason = "FAILED".equals(paymentStatus)
                ? DeterministicRandom.pick(plan.seed(), 82L, bookingIdx, DeterministicRandom.FAILURE_REASONS) : null;

        return new PaymentRow(
                deterministicUuid("pay", bookingIdx),
                bookingId,
                userId,
                provider,
                orderId,
                gatewayPayId,
                sig,
                amount,
                "INR",
                paymentStatus,
                bookingIdemKey + "::pay-init",
                failReason,
                0L,
                createdAt,
                updatedAt
        );
    }

    private List<OutboxRow> buildOutboxForBooking(
            int bookingIdx,
            String bookingId,
            String bookingRef,
            UserInfo customer,
            ServiceInfo hall,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal totalAmount,
            BigDecimal refundAmount,
            String bookingStatus,
            String cancelReason,
            String payFailureReason,
            Instant createdAt,
            Instant updatedAt
    ) {
        List<OutboxRow> list = new ArrayList<>(2);
        list.add(buildSingleOutbox(
                bookingIdx, 0, bookingId, bookingRef, customer, hall,
                eventDate, startTime, endTime, totalAmount, BigDecimal.ZERO,
                "BOOKING_CREATED", null, createdAt
        ));

        String outcomeEvent = switch (bookingStatus) {
            case "CONFIRMED" -> "BOOKING_CONFIRMED";
            case "PAYMENT_FAILED" -> "PAYMENT_FAILED";
            case "CANCELLED" -> "BOOKING_CANCELLED";
            case "EXPIRED" -> "BOOKING_EXPIRED";
            case "REFUNDED", "REFUND_INITIATED" -> "REFUND_PROCESSED";
            default -> null;
        };

        if (outcomeEvent != null) {
            String reason = "PAYMENT_FAILED".equals(outcomeEvent) ? payFailureReason : cancelReason;
            list.add(buildSingleOutbox(
                    bookingIdx, 1, bookingId, bookingRef, customer, hall,
                    eventDate, startTime, endTime, totalAmount, refundAmount,
                    outcomeEvent, reason, updatedAt
            ));
        }
        return list;
    }

    private OutboxRow buildSingleOutbox(
            int bookingIdx,
            int phase,
            String bookingId,
            String bookingRef,
            UserInfo customer,
            ServiceInfo hall,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal totalAmount,
            BigDecimal refundAmount,
            String eventType,
            String reason,
            Instant occurredAt
    ) {
        String eventId = deterministicUuid("evt-" + phase, bookingIdx);
        Map<String, Object> payloadMap = new LinkedHashMap<>();
        payloadMap.put("eventId", eventId);
        payloadMap.put("eventType", eventType);
        payloadMap.put("bookingId", bookingId);
        payloadMap.put("bookingReference", bookingRef);
        payloadMap.put("userId", customer.id());
        payloadMap.put("userEmail", customer.email());
        payloadMap.put("userName", customer.fullName());
        payloadMap.put("hallId", hall.id());
        payloadMap.put("hallName", hall.serviceName());
        payloadMap.put("eventDate", eventDate.toString());
        payloadMap.put("startTime", startTime.toString());
        payloadMap.put("endTime", endTime.toString());
        payloadMap.put("totalAmount", totalAmount);
        payloadMap.put("refundAmount", refundAmount);
        payloadMap.put("currency", "INR");
        payloadMap.put("reason", reason);
        payloadMap.put("occurredAt", occurredAt.toString());

        String json;
        try {
            json = JSON.writeValueAsString(payloadMap);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize BookingEvent payload", e);
        }

        int statusRoll = DeterministicRandom.pickIndex(plan.seed(), 91L + phase, bookingIdx, 1000);
        String outboxStatus;
        Instant publishedAt = null;
        int retries = 0;
        if (statusRoll < 985) {
            outboxStatus = "PUBLISHED";
            publishedAt = occurredAt.plusSeconds(2);
        } else if (statusRoll < 995) {
            outboxStatus = "PENDING";
        } else {
            outboxStatus = "FAILED";
            retries = 3;
        }

        return new OutboxRow(
                eventId,
                "Booking",
                bookingId,
                eventType,
                json,
                outboxStatus,
                retries,
                occurredAt,
                publishedAt
        );
    }

    // -------------------------------------------------------------------------
    // 7. Notification Generator (notification-service: 'notifications')
    // -------------------------------------------------------------------------

    public Document buildNotificationDocument(int notificationIdx) {
        if (plan.bookingCount() <= 0) {
            int custIdx = activeCustomerStart + DeterministicRandom.pickIndex(plan.seed(), 95L, notificationIdx, activeCustomerSpan);
            UserInfo customer = buildUserInfo(custIdx);
            return new Document("_id", notificationId(notificationIdx))
                    .append("eventId", deterministicUuid("ntf-evt", notificationIdx))
                    .append("userId", customer.id())
                    .append("title", "Welcome to Kalyan Vedic")
                    .append("message", "Explore verified convention halls and event services.")
                    .append("type", "BOOKING_CREATED")
                    .append("referenceId", deterministicUuid("bkg", notificationIdx))
                    .append("bookingReference", String.format("KV-202612-%06X", notificationIdx))
                    .append("read", notificationIdx % 3 != 0)
                    .append("createdAt", Date.from(anchorInstant.minus(Duration.ofHours(notificationIdx % 500))));
        }

        int bookingIdx = notificationIdx % plan.bookingCount();
        int wave = notificationIdx / plan.bookingCount();

        int scheduleIdx = plan.scheduleForBooking(bookingIdx);
        ScheduleInfo schedule = buildScheduleInfo(scheduleIdx);
        ServiceInfo hall = buildServiceInfo(scheduleIdx % activeVenueCount, false);
        int custIdx = activeCustomerStart + DeterministicRandom.pickIndex(plan.seed(), 61L, bookingIdx, activeCustomerSpan);
        UserInfo customer = buildUserInfo(custIdx);
        String bookingId = deterministicUuid("bkg", bookingIdx);
        String bookingRef = String.format("KV-%s-%06X",
                schedule.eventDate().format(BASIC_DATE), bookingIdx & 0xFFFFFF);
        String status = pickBookingStatus(plan.seed(), bookingIdx);
        int firstOffset = bookingIdx - plan.bookingStartForSchedule(scheduleIdx);
        int slotChoice = (DeterministicRandom.pickIndex(plan.seed(), 60L, scheduleIdx, 3) + firstOffset) % 3;
        String dateSlot = schedule.eventDate() + " (" + SLOT_STARTS[slotChoice] + " - " + SLOT_ENDS[slotChoice] + ")";

        String eventType;
        String eventId;
        if (wave == 0) {
            eventType = "BOOKING_CREATED";
            eventId = deterministicUuid("evt-0", bookingIdx);
        } else if (wave == 1 && !"PENDING_PAYMENT".equals(status)) {
            eventType = switch (status) {
                case "CONFIRMED" -> "BOOKING_CONFIRMED";
                case "PAYMENT_FAILED" -> "PAYMENT_FAILED";
                case "CANCELLED" -> "BOOKING_CANCELLED";
                case "EXPIRED" -> "BOOKING_EXPIRED";
                case "REFUNDED", "REFUND_INITIATED" -> "REFUND_PROCESSED";
                default -> "BOOKING_CREATED";
            };
            eventId = deterministicUuid("evt-1", bookingIdx);
        } else {
            // Reminder notification for bookings still pending payment or extra waves
            eventType = "PENDING_PAYMENT".equals(status) ? "BOOKING_CREATED" : "BOOKING_CONFIRMED";
            eventId = deterministicUuid("evt-extra-" + wave, notificationIdx);
        }

        String title = switch (eventType) {
            case "BOOKING_CREATED" -> "Reservation Hold Created";
            case "BOOKING_CONFIRMED" -> "Booking Confirmed!";
            case "PAYMENT_FAILED" -> "Payment Action Required";
            case "BOOKING_CANCELLED" -> "Booking Cancelled";
            case "BOOKING_EXPIRED" -> "Reservation Hold Expired";
            case "REFUND_PROCESSED" -> "Refund Processed";
            default -> "Booking Update";
        };

        String message = switch (eventType) {
            case "BOOKING_CREATED" -> "Your slot at " + hall.serviceName() + " on " + dateSlot
                    + " is held for 15 minutes. Complete payment to confirm (" + bookingRef + ").";
            case "BOOKING_CONFIRMED" -> "Congratulations! Your booking " + bookingRef + " for "
                    + hall.serviceName() + " on " + dateSlot + " is confirmed.";
            case "PAYMENT_FAILED" -> "Payment could not be completed for booking " + bookingRef
                    + ". Retry before your hold expires.";
            case "BOOKING_CANCELLED" -> "Booking " + bookingRef + " for " + hall.serviceName()
                    + " has been cancelled and the slot has been released.";
            case "BOOKING_EXPIRED" -> "Your temporary hold for " + hall.serviceName() + " (" + bookingRef
                    + ") expired because payment was not completed in time.";
            case "REFUND_PROCESSED" -> "A refund for booking " + bookingRef + " has been processed to your source payment method.";
            default -> "Update on booking " + bookingRef;
        };

        long ageHours = DeterministicRandom.nextInt(plan.seed(), 64L, bookingIdx, 1, 180 * 24);
        Instant createdAt = anchorInstant.minus(Duration.ofHours(ageHours));
        boolean read = DeterministicRandom.pickIndex(plan.seed(), 98L, notificationIdx, 100) < 68;

        return new Document("_id", notificationId(notificationIdx))
                .append("eventId", eventId)
                .append("userId", customer.id())
                .append("title", title)
                .append("message", message)
                .append("type", eventType)
                .append("referenceId", bookingId)
                .append("bookingReference", bookingRef)
                .append("read", read)
                .append("createdAt", Date.from(createdAt));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static List<String> pickUniqueUrls(long seed, int idx, String[] pool, int count) {
        int n = Math.min(count, pool.length);
        int start = DeterministicRandom.pickIndex(seed, 37L, idx, pool.length);
        List<String> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(pool[(start + i) % pool.length]);
        }
        return list;
    }

    private static List<String> pickUniqueSubset(long seed, long salt, int idx, String[] pool, int count) {
        int n = Math.min(count, pool.length);
        int start = DeterministicRandom.pickIndex(seed, salt, idx, pool.length);
        List<String> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(pool[(start + i * 2) % pool.length]);
        }
        return list;
    }
}
