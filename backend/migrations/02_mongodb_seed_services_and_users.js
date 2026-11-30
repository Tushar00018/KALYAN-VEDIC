/**
 * Kalyan Vedic - MongoDB Seed Migration Script
 *
 * Applicable for:
 *  - auth-service (collection: 'user')
 *  - service-management (collections: 'resource', 'service', 'review')
 *  - notification-service (collection: 'notifications')
 *
 * Can be run via:
 *   mongosh mongodb://localhost:27017/kalyan_vedic 02_mongodb_seed_services_and_users.js
 * Or applied to individual DBs if partitioned.
 */

// ------------------------------------------------------------------------------
// 1. Seed Users (auth-service: collection "user")
// Password hashes match BCrypt for: Password@123
// ------------------------------------------------------------------------------
const testPasswordHash = "$2a$10$wOq0sQf7U/jKzJzW4R56d.y4aXoYj7G.9iTfZkQ7eXoW.yC8iCgGy";

db.user.deleteMany({
    _id: { $in: ["usr-admin-01", "usr-provider-01", "usr-test-user-01"] }
});

db.user.insertMany([
    {
        _id: "usr-admin-01",
        firstName: "Vedic",
        lastName: "Admin",
        email: "admin@kalyanvedic.com",
        password: testPasswordHash,
        mobile: "+919999000001",
        isMobileVerified: true,
        isEmailVerified: true,
        type: "ADMIN",
        status: "ACTIVE",
        address: "Kalyan Vedic Central HQ, Indiranagar, Bengaluru",
        profile: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80",
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "usr-provider-01",
        firstName: "Sri Krishna",
        lastName: "Mandapam Services",
        email: "provider@kalyanvedic.com",
        password: testPasswordHash,
        mobile: "+919999000002",
        isMobileVerified: true,
        isEmailVerified: true,
        type: "PROVIDER",
        status: "ACTIVE",
        address: "South End Circle, Jayanagar, Bengaluru",
        profile: "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&w=400&q=80",
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "usr-test-user-01",
        firstName: "Ramesh",
        lastName: "Sharma",
        email: "ramesh.user@kalyanvedic.com",
        password: testPasswordHash,
        mobile: "+919876543210",
        isMobileVerified: true,
        isEmailVerified: true,
        type: "USER",
        status: "ACTIVE",
        address: "7th Phase JP Nagar, Bengaluru",
        profile: "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&w=400&q=80",
        createdAt: new Date(),
        updatedAt: new Date()
    }
]);

// ------------------------------------------------------------------------------
// 2. Seed Image Resources (service-management: collection "resource")
// ------------------------------------------------------------------------------
db.resource.deleteMany({
    _id: { $in: ["res-grand-palace", "res-sanskriti", "res-vedic-heritage", "res-catering-01", "res-decor-01", "res-music-01"] }
});

db.resource.insertMany([
    {
        _id: "res-grand-palace",
        images: [
            "https://images.unsplash.com/photo-1519167758481-83f550bb49b3?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1545232979-fbf6c6328639?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1464366400600-7168b8af9bc3?auto=format&fit=crop&w=1200&q=80"
        ]
    },
    {
        _id: "res-sanskriti",
        images: [
            "https://images.unsplash.com/photo-1511795409834-ef04bbd61622?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1520854221256-17451cc331bf?auto=format&fit=crop&w=1200&q=80"
        ]
    },
    {
        _id: "res-vedic-heritage",
        images: [
            "https://images.unsplash.com/photo-1583939003579-730e3918a45a?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1519741497674-611481863552?auto=format&fit=crop&w=1200&q=80"
        ]
    },
    {
        _id: "res-catering-01",
        images: [
            "https://images.unsplash.com/photo-1555244162-803834f70033?auto=format&fit=crop&w=1200&q=80",
            "https://images.unsplash.com/photo-1610057099443-fde8c4d50f91?auto=format&fit=crop&w=1200&q=80"
        ]
    },
    {
        _id: "res-decor-01",
        images: [
            "https://images.unsplash.com/photo-1527529482837-4698179dc6ce?auto=format&fit=crop&w=1200&q=80"
        ]
    },
    {
        _id: "res-music-01",
        images: [
            "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?auto=format&fit=crop&w=1200&q=80"
        ]
    }
]);

// ------------------------------------------------------------------------------
// 3. Seed Venues & Event Add-on Services (service-management: collection "service")
// ------------------------------------------------------------------------------
db.service.deleteMany({
    _id: { $in: [
        "hall-grand-palace-01",
        "hall-sanskrit-mandapam-02",
        "hall-vedic-heritage-03",
        "srv-catering-01",
        "srv-decor-01",
        "srv-music-01"
    ]}
});

db.service.insertMany([
    {
        _id: "hall-grand-palace-01",
        ownerId: "usr-provider-01",
        serviceName: "Grand Vedic Palace & Mandapam",
        serviceType: "LARGE_HALL",
        status: "ACTIVE",
        minCapacity: 200,
        maxCapacity: 1200,
        description: "Regal air-conditioned Vedic wedding palace featuring an authentic teakwood mandapam, bridal suite, acoustic hall, and dedicated dining lounge.",
        price: 8000.0,
        priceUnit: "PER_HOUR",
        address: "124 Bannerghatta Main Road, JP Nagar",
        city: "Bengaluru",
        latitude: 12.9081,
        longitude: 77.5982,
        facilities: [
            "Air Conditioning",
            "Covered Valet Parking (250+ cars)",
            "Authentic Vedic Homa Kunda Pit",
            "Separate Dining Hall (500 capacity)",
            "Luxury Green Rooms (4)",
            "Power Backup & Genset"
        ],
        averageRating: 4.8,
        reviewCount: 24,
        resource: {
            $ref: "resource",
            $id: "res-grand-palace"
        },
        data: {
            depositRequired: 25000,
            curfewTime: "23:30",
            liquorAllowed: false
        },
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "hall-sanskrit-mandapam-02",
        ownerId: "usr-provider-01",
        serviceName: "Sanskriti Heritage Mandapam",
        serviceType: "MEDIUM_HALL",
        status: "ACTIVE",
        minCapacity: 80,
        maxCapacity: 450,
        description: "Intimate traditional convention hall adorned with classic South Indian brass pillars and Chettinad architecture. Ideal for Naming Ceremonies, Engagements, and Upanayanam.",
        price: 4500.0,
        priceUnit: "PER_HOUR",
        address: "88 Malleshwaram 18th Cross",
        city: "Bengaluru",
        latitude: 13.0031,
        longitude: 77.5685,
        facilities: [
            "Central AC",
            "Parking (80 cars)",
            "Pooja Stage & Floral Rigging",
            "Pure Veg Kitchen & Dining Hall",
            "Bridal Suite"
        ],
        averageRating: 4.9,
        reviewCount: 38,
        resource: {
            $ref: "resource",
            $id: "res-sanskriti"
        },
        data: {
            depositRequired: 15000,
            curfewTime: "22:30",
            liquorAllowed: false
        },
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "hall-vedic-heritage-03",
        ownerId: "usr-provider-01",
        serviceName: "Vedic Heritage Mini Kalyana Bhavan",
        serviceType: "MINI_HALL",
        status: "ACTIVE",
        minCapacity: 30,
        maxCapacity: 150,
        description: "Serene boutique hall crafted for sacred Vedic rituals, Satyanarayana Vratha, Shashtipoorthi, and intimate family celebrations.",
        price: 2500.0,
        priceUnit: "PER_HOUR",
        address: "42 Bull Temple Road, Basavanagudi",
        city: "Bengaluru",
        latitude: 12.9423,
        longitude: 77.5681,
        facilities: [
            "AC & Air Purification",
            "Priest Pooja Arrangement Stand",
            "Bhojana Shala (Traditional Sitting & Table)",
            "Audio Speaker Setup"
        ],
        averageRating: 4.7,
        reviewCount: 16,
        resource: {
            $ref: "resource",
            $id: "res-vedic-heritage"
        },
        data: {
            depositRequired: 8000,
            curfewTime: "22:00",
            liquorAllowed: false
        },
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "srv-catering-01",
        ownerId: "usr-provider-01",
        serviceName: "Traditional South Indian Pure Veg Feast",
        serviceType: "CATERING",
        status: "ACTIVE",
        minCapacity: 50,
        maxCapacity: 1500,
        description: "Authentic Sattvic Vedic catering served on plantain leaves. Includes traditional sweets, rasam, bisibelebath, payasam, and fresh filter coffee.",
        price: 450.0,
        priceUnit: "PER_PLATE",
        address: "Basavanagudi Central Kitchen",
        city: "Bengaluru",
        latitude: 12.9400,
        longitude: 77.5700,
        facilities: [
            "Banana Leaf Traditional Service",
            "Live Dosa & Appam Counters",
            "Sattvic (No Onion/Garlic option available)",
            "Trained Uniformed Service Staff"
        ],
        averageRating: 4.9,
        reviewCount: 52,
        resource: {
            $ref: "resource",
            $id: "res-catering-01"
        },
        data: {
            cuisineType: "Sattvic South Indian",
            tastingAvailable: true
        },
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "srv-decor-01",
        ownerId: "usr-provider-01",
        serviceName: "Vedic Floral Mandapam & Jasmine Entrance",
        serviceType: "DECORATION",
        status: "ACTIVE",
        minCapacity: 1,
        maxCapacity: 1,
        description: "Fresh marigold, lotus, and Madurai jasmine floral art decor with brass lamps, traditional torans, and temple backdrop lighting.",
        price: 6000.0,
        priceUnit: "FLAT",
        address: "JP Nagar",
        city: "Bengaluru",
        latitude: 12.9100,
        longitude: 77.5900,
        facilities: [
            "Fresh Eco-friendly Flowers",
            "Brass Deepam Lamps & Rangoli",
            "LED Accent Mood Lighting",
            "Eco-friendly teardown"
        ],
        averageRating: 4.8,
        reviewCount: 29,
        resource: {
            $ref: "resource",
            $id: "res-decor-01"
        },
        data: {
            customThemes: true
        },
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        _id: "srv-music-01",
        ownerId: "usr-provider-01",
        serviceName: "Live Nadaswaram & Classical Carnatic Troupe",
        serviceType: "MUSIC",
        status: "ACTIVE",
        minCapacity: 1,
        maxCapacity: 1,
        description: "Auspicious Mangala Vadya (Nadaswaram & Thavil) ensemble accompanied by flute and veena instrumental artists.",
        price: 6000.0,
        priceUnit: "PER_EVENT",
        address: "Malleshwaram",
        city: "Bengaluru",
        latitude: 13.0000,
        longitude: 77.5700,
        facilities: [
            "4-Piece Traditional Artist Ensemble",
            "Auspicious Muhurtham Timed Recitals",
            "Sound System & Mic Set Included"
        ],
        averageRating: 5.0,
        reviewCount: 19,
        resource: {
            $ref: "resource",
            $id: "res-music-01"
        },
        data: {
            durationHours: 4
        },
        createdAt: new Date(),
        updatedAt: new Date()
    }
]);

// ------------------------------------------------------------------------------
// 4. Seed Reviews (service-management: collection "review")
// ------------------------------------------------------------------------------
db.review.deleteMany({
    serviceId: { $in: ["hall-grand-palace-01", "hall-sanskrit-mandapam-02"] }
});

db.review.insertMany([
    {
        serviceId: "hall-grand-palace-01",
        userId: "usr-test-user-01",
        userName: "Ramesh Sharma",
        rating: 5,
        message: "Extraordinary ambiance! The authentic Vedic architecture and spacious dining hall made our family wedding memorable.",
        createdAt: new Date(Date.now() - 86400000 * 3)
    },
    {
        serviceId: "hall-grand-palace-01",
        userId: "usr-test-user-02",
        userName: "Priya Venkatesh",
        rating: 5,
        message: "Flawless AC and pristine green rooms. Valet parking was managed very smoothly for 800+ guests.",
        createdAt: new Date(Date.now() - 86400000 * 7)
    },
    {
        serviceId: "hall-sanskrit-mandapam-02",
        userId: "usr-test-user-01",
        userName: "Ramesh Sharma",
        rating: 5,
        message: "Booked for our son's naming ceremony. Traditional brass pillars and lighting made the photos look heavenly.",
        createdAt: new Date(Date.now() - 86400000 * 2)
    }
]);

// ------------------------------------------------------------------------------
// 5. Seed Notifications (notification-service: collection "notifications")
// ------------------------------------------------------------------------------
db.notifications.deleteMany({
    userId: "usr-test-user-01"
});

db.notifications.insertMany([
    {
        eventId: "evt-seed-1001",
        userId: "usr-test-user-01",
        title: "Booking Confirmed - KV-202612-8921",
        message: "Your booking for Grand Vedic Palace & Mandapam on 2026-12-15 has been confirmed successfully.",
        type: "BOOKING_CONFIRMED",
        referenceId: "bkg-1001-sample",
        bookingReference: "KV-202612-8921",
        read: false,
        createdAt: new Date(Date.now() - 3600000 * 5)
    },
    {
        eventId: "evt-seed-1002",
        userId: "usr-test-user-01",
        title: "Payment Received - ₹79,650",
        message: "Payment of ₹79,650.00 via Sandbox Gateway has been authorized and captured.",
        type: "PAYMENT_SUCCESS",
        referenceId: "pay-1001-sample",
        bookingReference: "KV-202612-8921",
        read: true,
        createdAt: new Date(Date.now() - 3600000 * 6)
    }
]);
