# Service Management Module (`service-management`)

Convention halls, event services, media upload, search/discovery, reviews, and audit tracking microservice (`port: 4040`, context path: `/serviceMgmt`).

## Key Capabilities & Improvements
- **Paginated & Filtered Discovery (`GET /service/discover`)**: Filters by `category`, `serviceType`, `city`, `search`, `minCapacity`, `maxCapacity`, `minPrice`, `maxPrice`, `facility`, `ownerId`, and sorting (`price`, `averageRating`, `maxCapacity`, `createdAt`).
- **Single Resource Endpoint (`GET /service/id/{id}`)**: Cached lookup by ID with `404` handling for missing or soft-deleted items.
- **Provider Ownership & BOLA Enforcement (`RequestIdentityResolver`)**:
  - `POST /service`, `PUT /service/{id}`, `DELETE /service/{id}`, `POST /service/upload` require `PROVIDER` or `ADMIN` roles; mutations enforce resource ownership.
  - `GET /service/recent-viewed` uses authenticated identity; `GET /service/recent-viewed/{userId}` enforces self-or-admin access.
  - `GET /service/loadElasticData` restricted to `ADMIN`, with batch `findAllById` eliminating the N+1 query.
- **Reviews & Ratings**: `POST /service/{serviceId}/reviews` and `GET /service/{serviceId}/reviews` with automatic aggregate `averageRating` and `reviewCount` recalculation.
- **Resilient Redis Caching & Safe File Uploads**: Per-cache TTLs (`services` 5m, `serviceById` 10m, `audits` 2m), graceful degradation via `CacheErrorHandler` on Redis outage, and magic-byte + MIME validation on image uploads (`JPEG`, `PNG`, `WEBP`, <= 5MB).
- **Idempotent Kafka Consumer (`ServiceConsumer`)**: Protects Elasticsearch index from stale/out-of-order replays using `updatedAt`.

## Configuration
All secrets and infrastructure hosts in `bootstrap.yml` are parameterized via environment variables:
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
- `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`
- `KAFKA_BOOTSTRAP_SERVERS`
- `CONFIG_SERVER`, `CONFIG_ENABLED`, `CONFIG_FAIL_FAST`

## Testing
```bash
cd backend
mvn test -pl service-management
```
