package com.kalyanvedic.seeder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalyanvedic.seeder.config.SeederConfig;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory;
import com.kalyanvedic.seeder.generator.DeterministicEntityFactory.*;
import com.kalyanvedic.seeder.model.SeedPlan;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DeterministicEntityFactoryTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void seedPlanScale1ShouldTargetOneMillionMongoAndOneMillionPostgres() throws Exception {
        SeederConfig cfg = SeederConfig.load(new String[]{"--scale", "1.0"});
        SeedPlan plan = SeedPlan.from(cfg);

        assertEquals(1_000_000L, plan.expectedMongoTotal());
        assertEquals(50_000, plan.userCount());
        assertEquals(10_000, plan.serviceCount());
        assertEquals(180_000, plan.reviewCount());
        assertEquals(455_000, plan.auditCount());
        assertEquals(155_000, plan.bookingCount());
        assertEquals(295_000, plan.notificationCount());
        assertEquals(465_000L, plan.expectedElasticTotal());
    }

    @Test
    void scheduleToBookingBijectionShouldBeExactForAllRemainders() {
        for (int bookings : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 99, 100, 101, 155_000}) {
            int schedules = SeedPlan.computeScheduleCountForBookings(bookings);
            SeedPlan plan = new SeedPlan(2026L, 1000, 5, 50, 945, 200, 110, 90, 1000, 1000, bookings, schedules, bookings, 365);

            int total = 0;
            for (int s = 0; s < plan.scheduleCount(); s++) {
                int start = plan.bookingStartForSchedule(s);
                int cnt = plan.bookingsInSchedule(s);
                assertTrue(cnt >= 1 && cnt <= 2);
                assertEquals(total, start);
                for (int off = 0; off < cnt; off++) {
                    assertEquals(s, plan.scheduleForBooking(start + off));
                }
                total += cnt;
            }
            assertEquals(bookings, total, "Mismatch for bookings=" + bookings);
        }
    }

    @Test
    void reviewPartitioningAndAverageRatingsShouldMatchExactly() throws Exception {
        SeederConfig cfg = SeederConfig.load(new String[]{
                "--users", "200", "--services", "35", "--reviews", "389",
                "--audits", "100", "--bookings", "50", "--notifications", "50"
        });
        SeedPlan plan = SeedPlan.from(cfg);
        DeterministicEntityFactory factory = new DeterministicEntityFactory(plan, cfg.getTestPassword());

        Map<String, List<Integer>> actualRatingsByService = new HashMap<>();
        for (int r = 0; r < plan.reviewCount(); r++) {
            Document rev = factory.buildReviewDocument(r);
            int rating = rev.getInteger("rating");
            assertTrue(rating >= 1 && rating <= 5);
            String svcId = rev.getString("serviceId");
            actualRatingsByService.computeIfAbsent(svcId, k -> new ArrayList<>()).add(rating);
        }

        int totalObservedReviews = 0;
        for (int s = 0; s < plan.serviceCount(); s++) {
            ServiceInfo info = factory.buildServiceInfo(s, true);
            List<Integer> list = actualRatingsByService.getOrDefault(info.id(), List.of());
            assertEquals(list.size(), info.reviewCount(), "Review count mismatch for " + info.id());
            if (!list.isEmpty()) {
                double expectedAvg = Math.round(list.stream().mapToInt(Integer::intValue).average().orElse(0) * 10.0) / 10.0;
                assertEquals(expectedAvg, info.averageRating(), 0.0001, "Avg rating mismatch for " + info.id());
            }
            totalObservedReviews += list.size();
        }
        assertEquals(plan.reviewCount(), totalObservedReviews);
    }

    @Test
    void crossDatabaseReferencesPricingSlotsAndConstraintsShouldBeValid() throws Exception {
        SeederConfig cfg = SeederConfig.load(new String[]{
                "--users", "500", "--services", "40", "--reviews", "400",
                "--audits", "500", "--bookings", "300", "--notifications", "650"
        });
        SeedPlan plan = SeedPlan.from(cfg);
        DeterministicEntityFactory factory = new DeterministicEntityFactory(plan, cfg.getTestPassword());
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        Set<String> userIds = new HashSet<>();
        Set<String> emails = new HashSet<>();
        Set<String> mobiles = new HashSet<>();
        for (int i = 0; i < plan.userCount(); i++) {
            Document u = factory.buildUserDocument(i);
            assertTrue(userIds.add(u.getString("_id")));
            assertTrue(emails.add(u.getString("email")));
            assertTrue(mobiles.add(u.getString("mobile")));
            assertTrue(u.getString("mobile").matches("^\\+?[0-9]{10,15}$"));
            if (i == 0 || i == plan.userCount() - 1) {
                assertTrue(encoder.matches("Password@123", u.getString("password")));
            }
        }

        Set<String> serviceIds = new HashSet<>();
        Set<String> activeHallIds = new HashSet<>();
        Set<String> activeAddonIds = new HashSet<>();
        for (int s = 0; s < plan.serviceCount(); s++) {
            ServiceInfo info = factory.buildServiceInfo(s, true);
            Document mongoSvc = factory.buildServiceMongoDocument(info);
            Map<String, Object> esSvc = factory.buildServiceElasticMap(info);

            assertTrue(serviceIds.add(info.id()));
            assertTrue(userIds.contains(info.ownerId()));
            assertEquals(info.serviceName(), esSvc.get("serviceName"));
            assertEquals(info.resourceId(), mongoSvc.getString("resource"));
            assertTrue(esSvc.get("resource") instanceof Map);

            if ("ACTIVE".equals(info.status())) {
                if (s < plan.venueCount()) {
                    activeHallIds.add(info.id());
                } else {
                    activeAddonIds.add(info.id());
                }
            }
        }

        Set<String> scheduleIds = new HashSet<>();
        Set<String> bookingRefs = new HashSet<>();
        Set<String> orderIds = new HashSet<>();
        Set<String> outboxEventIds = new HashSet<>();

        for (int schedIdx = 0; schedIdx < plan.scheduleCount(); schedIdx++) {
            ScheduleInfo sched = factory.buildScheduleInfo(schedIdx);
            assertTrue(scheduleIds.add(sched.id()), "Duplicate schedule anchor: " + sched.id());

            List<BookingAggregate> bookings = factory.buildBookingsForSchedule(schedIdx);
            // Verify slots within the same (hall, date) are strictly non-overlapping
            for (int a = 0; a < bookings.size(); a++) {
                BookingAggregate ba = bookings.get(a);
                assertTrue(userIds.contains(ba.userId()));
                assertTrue(activeHallIds.contains(ba.hallId()));
                assertTrue(bookingRefs.add(ba.bookingReference()));
                assertTrue(orderIds.add(ba.payment().gatewayOrderId()));
                assertTrue(ba.endTime().isAfter(ba.startTime()));
                assertTrue(ba.guestCount() > 0);

                // Pricing math invariant
                BigDecimal expectedSub = ba.baseHallAmount().add(ba.addonsAmount());
                BigDecimal expectedTax = expectedSub.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
                assertEquals(expectedTax, ba.taxAmount());
                assertEquals(expectedSub.add(expectedTax), ba.totalAmount());

                for (BookingAddonRow addon : ba.addons()) {
                    assertTrue(activeAddonIds.contains(addon.serviceId()));
                    assertEquals(addon.unitPrice().multiply(BigDecimal.valueOf(addon.quantity())), addon.totalPrice());
                }

                for (OutboxRow ob : ba.outboxEvents()) {
                    assertTrue(outboxEventIds.add(ob.id()));
                    JsonNode node = JSON.readTree(ob.payload());
                    assertEquals(ob.id(), node.get("eventId").asText());
                    assertEquals(ba.bookingId(), node.get("bookingId").asText());
                }

                for (int b = a + 1; b < bookings.size(); b++) {
                    BookingAggregate bb = bookings.get(b);
                    boolean overlaps = ba.startTime().isBefore(bb.endTime()) && ba.endTime().isAfter(bb.startTime());
                    assertFalse(overlaps, "Overlapping slots on same hall/date: " + sched.id());
                }
            }
        }

        // Notifications should have unique eventIds and valid userIds
        Set<String> notifEventIds = new HashSet<>();
        for (int n = 0; n < plan.notificationCount(); n++) {
            Document doc = factory.buildNotificationDocument(n);
            assertTrue(notifEventIds.add(doc.getString("eventId")), "Duplicate notification eventId");
            assertTrue(userIds.contains(doc.getString("userId")));
        }
    }

    @Test
    void cliFlagsShouldConfigureCleanOnlyScaleAndBatchSizes() throws Exception {
        SeederConfig cfg = SeederConfig.load(new String[]{
                "--scale", "0.01", "--threads", "8", "--batch-size", "1000", "--clean-only", "--targets", "postgres,mongo"
        });
        assertTrue(cfg.isCleanOnly());
        assertTrue(cfg.isCleanBeforeSeed());
        assertEquals(8, cfg.getThreads());
        assertEquals(1000, cfg.getMongoBatchSize());
        assertEquals(1000, cfg.getPostgresBatchSize());
        assertEquals(1000, cfg.getElasticBatchSize());
        assertEquals(Set.of("postgres", "mongo"), cfg.getTargets());
        assertEquals(500, cfg.getUsers());
        assertEquals(100, cfg.getServices());
    }
}
