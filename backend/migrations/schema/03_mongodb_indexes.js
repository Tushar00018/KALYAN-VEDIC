/**
 * Kalyan Vedic - MongoDB Index Creation Script
 * Matches @Indexed annotations and high-frequency discovery/query patterns.
 * Run:
 *   mongosh mongodb://localhost:27017/kalyan-vedic backend/migrations/schema/03_mongodb_indexes.js
 */

// 1. auth-service: 'user'
db.user.createIndex({ email: 1 }, { unique: true, name: "uk_user_email" });
db.user.createIndex({ mobile: 1 }, { unique: true, name: "uk_user_mobile" });
db.user.createIndex({ type: 1, status: 1 }, { name: "idx_user_type_status" });

// 2. service-management: 'service'
db.service.createIndex({ ownerId: 1, status: 1 }, { name: "idx_service_owner_status" });
db.service.createIndex({ status: 1, serviceType: 1, city: 1, price: 1 }, { name: "idx_service_discover_compound" });
db.service.createIndex({ serviceName: 1 }, { name: "idx_service_name" });
db.service.createIndex({ city: 1 }, { name: "idx_service_city" });
db.service.createIndex({ createdAt: -1 }, { name: "idx_service_created_desc" });

// 3. service-management: 'review'
db.review.createIndex({ serviceId: 1, createdAt: -1 }, { name: "idx_review_service_created" });
db.review.createIndex({ userId: 1 }, { name: "idx_review_user" });

// 4. service-management: 'audit'
db.audit.createIndex({ userId: 1, type: 1, createdDate: -1 }, { name: "idx_audit_user_type_created" });
db.audit.createIndex({ type: 1, createdDate: -1 }, { name: "idx_audit_type_created" });

// 5. notification-service: 'notifications'
db.notifications.createIndex({ eventId: 1 }, { unique: true, name: "uk_notification_event_id" });
db.notifications.createIndex({ userId: 1, createdAt: -1 }, { name: "idx_notification_user_created" });
db.notifications.createIndex({ userId: 1, read: 1 }, { name: "idx_notification_user_read" });

print("MongoDB indexes ensured successfully across user, service, review, audit, and notifications.");
