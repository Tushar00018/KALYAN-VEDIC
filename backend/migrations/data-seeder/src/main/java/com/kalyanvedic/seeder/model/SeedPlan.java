package com.kalyanvedic.seeder.model;

import com.kalyanvedic.seeder.config.SeederConfig;

/**
 * Immutable execution plan computing exact partition boundaries and derived entity counts
 * so every worker thread generates strictly disjoint, cross-database consistent IDs.
 */
public record SeedPlan(
        long seed,
        int userCount,
        int adminCount,
        int providerCount,
        int customerCount,
        int serviceCount,
        int venueCount,
        int addonServiceCount,
        int reviewCount,
        int auditCount,
        int bookingCount,
        int scheduleCount,
        int notificationCount,
        int totalDaysSpan
) {
    public static SeedPlan from(SeederConfig config) {
        int users = Math.max(3, config.getUsers());
        int admins = Math.max(1, Math.min(users / 100, Math.max(1, users / 1000)));
        if (users >= 1000) {
            admins = Math.max(5, users / 1000);
        }
        int providers = Math.max(1, (int) Math.round(users * 0.05));
        if (admins + providers >= users) {
            providers = Math.max(1, (users - admins) / 3);
        }
        int customers = users - admins - providers;

        int services = Math.max(2, config.getServices());
        int venues = Math.max(1, (int) Math.round(services * 0.55));
        if (venues >= services) {
            venues = services - 1;
        }
        int addons = services - venues;

        int reviews = Math.max(0, config.getReviews());
        int audits = Math.max(0, config.getAudits());
        int bookings = Math.max(0, config.getBookings());
        int notifications = Math.max(0, config.getNotifications());

        // Pair schedules (2k, 2k+1) yield 1 + 2 = 3 bookings per pair -> ~1.5 bookings per (hall, date)
        int pairs = bookings / 3;
        int rem = bookings % 3;
        int schedules = pairs * 2 + (rem > 0 ? 1 : 0) + (rem == 2 ? 1 : 0);
        // Actually: schedule 2k has 1 booking, schedule 2k+1 has 2 bookings.
        // If rem==1 -> +1 schedule (1 booking). If rem==2 -> +1 schedule (2 bookings, or 2 schedules).
        // Make formula exact and invertible:
        // even schedule s=2k owns 1 booking; odd schedule s=2k+1 owns 2 bookings (unless last is partial)
        schedules = computeScheduleCountForBookings(bookings);

        int daysSpan = Math.max(365, (schedules / venues) + 30);

        return new SeedPlan(
                config.getSeed(),
                users,
                admins,
                providers,
                customers,
                services,
                venues,
                addons,
                reviews,
                audits,
                bookings,
                schedules,
                notifications,
                daysSpan
        );
    }

    public static int computeScheduleCountForBookings(int bookings) {
        if (bookings <= 0) {
            return 0;
        }
        int fullPairs = bookings / 3;
        int rem = bookings % 3;
        return switch (rem) {
            case 0 -> fullPairs * 2;
            case 1 -> fullPairs * 2 + 1; // even schedule with 1 slot
            case 2 -> fullPairs * 2 + 2; // even (1) + odd-truncated (1)
            default -> throw new IllegalStateException("Unexpected mod 3: " + rem);
        };
    }

    /**
     * Exact number of bookings assigned to schedule index {@code s in [0, scheduleCount)}.
     */
    public int bookingsInSchedule(int scheduleIndex) {
        if (scheduleIndex < 0 || scheduleIndex >= scheduleCount) {
            return 0;
        }
        int startBooking = bookingStartForSchedule(scheduleIndex);
        int remaining = bookingCount - startBooking;
        int target = (scheduleIndex % 2 == 0) ? 1 : 2;
        return Math.min(target, Math.max(0, remaining));
    }

    public int bookingStartForSchedule(int scheduleIndex) {
        int pairs = scheduleIndex / 2;
        int rem = scheduleIndex % 2;
        return pairs * 3 + rem;
    }

    public int scheduleForBooking(int bookingIndex) {
        int pairs = bookingIndex / 3;
        int rem = bookingIndex % 3;
        return pairs * 2 + (rem == 0 ? 0 : 1);
    }

    public long expectedMongoTotal() {
        return (long) userCount + serviceCount + serviceCount + reviewCount + auditCount + notificationCount;
    }

    public long expectedElasticTotal() {
        return (long) serviceCount + auditCount;
    }
}
