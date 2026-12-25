/**
 * Kalyan Vedic - MongoDB Verification Script
 * Run:
 *   mongosh mongodb://localhost:27017/kalyan-vedic backend/migrations/verify/verify_mongodb.js
 */

const collections = ["user", "resource", "service", "review", "audit", "notifications"];
print("=== 1. MongoDB Collection Counts ===");
let totalDocs = 0;
collections.forEach(c => {
    const cnt = db.getCollection(c).countDocuments({});
    totalDocs += cnt;
    print(`  ${c.padEnd(16)} : ${cnt}`);
});
print(`  TOTAL_MONGODB    : ${totalDocs}`);

print("\n=== 2. User Type & Status Distribution ===");
db.user.aggregate([
    { $group: { _id: { type: "$type", status: "$status" }, count: { $sum: 1 } } },
    { $sort: { count: -1 } }
]).forEach(doc => printjson(doc));

print("\n=== 3. Service Type & Status Distribution ===");
db.service.aggregate([
    { $group: { _id: { serviceType: "$serviceType", status: "$status" }, count: { $sum: 1 } } },
    { $sort: { count: -1 } }
]).forEach(doc => printjson(doc));

print("\n=== 4. Audit Type Distribution ===");
db.audit.aggregate([
    { $group: { _id: "$type", count: { $sum: 1 } } },
    { $sort: { count: -1 } }
]).forEach(doc => printjson(doc));

print("\n=== 5. Notification Type & Read Distribution ===");
db.notifications.aggregate([
    { $group: { _id: { type: "$type", read: "$read" }, count: { $sum: 1 } } },
    { $sort: { count: -1 } }
]).forEach(doc => printjson(doc));

print("\n=== 6. Mandatory Field & Consistency Checks (All Violations MUST Be 0) ===");
const missingUserFields = db.user.countDocuments({
    $or: [{ email: null }, { mobile: null }, { type: null }, { status: null }, { password: null }]
});
const missingServiceFields = db.service.countDocuments({
    $or: [{ ownerId: null }, { serviceName: null }, { serviceType: null }, { status: null }, { city: null }, { resource: null }]
});
const invalidRatings = db.review.countDocuments({
    $or: [{ rating: { $lt: 1 } }, { rating: { $gt: 5 } }, { serviceId: null }, { userId: null }]
});
const missingNotifications = db.notifications.countDocuments({
    $or: [{ eventId: null }, { userId: null }, { type: null }]
});

print(`  missingUserFields    : ${missingUserFields}`);
print(`  missingServiceFields : ${missingServiceFields}`);
print(`  invalidRatings       : ${invalidRatings}`);
print(`  missingNotifications : ${missingNotifications}`);
