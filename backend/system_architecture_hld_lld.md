# Kalyan Vedic – Architecture & Design Specification (HLD & LLD)

---

## 1. High-Level Design (HLD) Architecture

The High-Level Design outlines the system topology, client touchpoints, microservices boundaries, data tier, event-driven messaging, caching, and observability infrastructure.

### 1.1 HLD System Flowchart

```mermaid
flowchart TD
    subgraph ClientLayer["Client Layer (Frontend)"]
        Browser["React 19 SPA (Vite + TailwindCSS)"]
        AdminPortal["Admin & Vendor Dashboard"]
    end

    subgraph EdgeLayer["Edge / Ingress Layer"]
        Gateway["Spring Cloud API Gateway (:9090)<br/>- JWT Authentication & RBAC<br/>- Rate Limiting (Token Bucket)<br/>- Correlation ID Injection<br/>- Resilience4j Circuit Breakers"]
    end

    subgraph ConfigDiscovery["Configuration & Service Mesh"]
        ConfigServer["Spring Cloud Config Server (:5050)<br/>Git-backed Centralized Properties"]
        EurekaServer["Netflix Eureka Server (:8761)<br/>Service Registry & Heartbeats"]
    end

    subgraph MicroservicesTier["Microservices Application Tier"]
        AuthSvc["Auth Service (:8080)<br/>- User Auth, JWT Issuance<br/>- Refresh Tokens, Password Hashing"]
        ServiceMgmt["Service Management (:4040)<br/>- Venue Discovery & Catalog<br/>- Dynamic Filtering & Reviews<br/>- Cloudinary Media Ingestion"]
        BookingSvc["Booking Service (:7070)<br/>- ACID Transactions & Slot Locking<br/>- Payment Reconciliation<br/>- Transactional Outbox Pattern"]
        NotifySvc["Notification Service (:6060)<br/>- Realtime In-App SSE / Polling<br/>- Email & Event Notifications"]
    end

    subgraph DataStorageLayer["Data & Persistence Layer"]
        MongoAuth[("MongoDB - User DB")]
        MongoCatalog[("MongoDB - Service Catalog")]
        PostgresBooking[("PostgreSQL 16 - Booking DB<br/>ACID Isolation & Row Locks")]
        MongoNotify[("MongoDB - Notification DB")]
        ElasticSearch[("Elasticsearch 8.x<br/>(Faceted Discovery & Geospatial)")]
    end

    subgraph CachingMessaging["Caching & Asynchronous Messaging Layer"]
        RedisCluster[("Redis 7.x Cache & Locks<br/>- TTL Caching<br/>- Distributed Idempotency Locks<br/>- Gateway Rate Limiter")]
        KafkaCluster{{"Apache Kafka Message Broker<br/>Topic: booking-events<br/>Topic: payment-events"}}
    end

    subgraph ObservabilityLayer["Observability & Monitoring Stack"]
        Prometheus["Prometheus TSDB (:9095)<br/>Pulls /actuator/prometheus"]
        Grafana["Grafana Dashboards (:3000 / :3001)<br/>SLA, p95/p99 Latency, RPS"]
        AlertManager["Alertmanager (:9093)"]
    end

    %% Client Interactions
    Browser -->|HTTPS REST| Gateway
    AdminPortal -->|HTTPS REST| Gateway

    %% Gateway Routing
    Gateway -->|JWT Authenticated| AuthSvc
    Gateway -->|Read/Write Catalog| ServiceMgmt
    Gateway -->|Transactional Calls| BookingSvc
    Gateway -->|Read Notifications| NotifySvc

    %% Service Registry & Config
    AuthSvc -.-> EurekaServer
    ServiceMgmt -.-> EurekaServer
    BookingSvc -.-> EurekaServer
    NotifySvc -.-> EurekaServer
    AuthSvc -.-> ConfigServer
    ServiceMgmt -.-> ConfigServer
    BookingSvc -.-> ConfigServer

    %% Persistence Links
    AuthSvc --> MongoAuth
    ServiceMgmt --> MongoCatalog
    ServiceMgmt -.->|Search Fallback / Dual Index| ElasticSearch
    BookingSvc --> PostgresBooking
    NotifySvc --> MongoNotify

    %% Caching & Distributed Coordination
    ServiceMgmt <-->|Cache-Aside (TTL 1h)| RedisCluster
    BookingSvc <-->|Distributed Lock / Idempotency| RedisCluster
    Gateway <-->|Sliding Window Token Bucket| RedisCluster

    %% Event Messaging
    BookingSvc -->|Transactional Outbox Publisher| KafkaCluster
    KafkaCluster -->|Consumer: 'booking-group'| NotifySvc
    KafkaCluster -->|Consumer: 'analytics-group'| ServiceMgmt

    %% Observability
    Prometheus -->|Scrape Actuator Metrics| Gateway
    Prometheus -->|Scrape Actuator Metrics| AuthSvc
    Prometheus -->|Scrape Actuator Metrics| ServiceMgmt
    Prometheus -->|Scrape Actuator Metrics| BookingSvc
    Prometheus -->|Scrape Actuator Metrics| NotifySvc
    Grafana -->|PromQL Queries| Prometheus
    Prometheus -->|Fire Alerts| AlertManager
```

---

## 2. Low-Level Design (LLD) Class Diagram

The Low-Level Design specifies the class hierarchies, attributes, method signatures, design patterns (Transactional Outbox, Strategy Pattern, Cache-Aside, Domain Repositories), and relationships across the core microservices.

### 2.1 Core Services LLD Flowchart & Class Diagram

```mermaid
classDiagram
    direction TB

    %% ==========================================
    %% COMMON MODULE & CROSS-CUTTING CONCERNS
    %% ==========================================
    namespace CommonModule {
        class ApiResponse~T~ {
            +Boolean success
            +T data
            +ErrorResponse error
            +String correlationId
            +Instant timestamp
            +builder()
        }
        class ErrorResponse {
            +String code
            +String message
            +String path
            +String timestamp
        }
        class JwtUtil {
            -String secretKey
            -Long expirationTime
            +generateToken(UserDto) String
            +validateToken(String) Boolean
            +extractUserId(String) String
            +extractRoles(String) List~String~
        }
        class BusinessException {
            +String code
            +String message
            +int httpStatus
        }
        class CorrelationIdFilter {
            +doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
        }
    }

    %% ==========================================
    %% AUTH SERVICE
    %% ==========================================
    namespace AuthService {
        class AuthController {
            -AuthService authService
            +register(RegisterRequest) ResponseEntity~ApiResponse~
            +login(LoginRequest) ResponseEntity~ApiResponse~
            +refresh(RefreshTokenRequest) ResponseEntity~ApiResponse~
            +logout(HttpServletRequest) ResponseEntity~ApiResponse~
            +validateToken(String) ResponseEntity~ApiResponse~
        }
        class AuthService {
            <<interface>>
            +registerUser(RegisterRequest) UserDto
            +authenticateUser(LoginRequest) AuthResponse
            +refreshUserToken(String) AuthResponse
            +invalidateSession(String) void
        }
        class AuthServiceImpl {
            -UserRepository userRepository
            -PasswordEncoder passwordEncoder
            -JwtUtil jwtUtil
            -RedisTemplate redisTemplate
            +registerUser(RegisterRequest) UserDto
            +authenticateUser(LoginRequest) AuthResponse
            +refreshUserToken(String) AuthResponse
            +invalidateSession(String) void
        }
        class User {
            +String id
            +String email
            +String passwordHash
            +String fullName
            +String phone
            +UserType userType
            +UserStatus status
            +Instant createdAt
            +Instant updatedAt
        }
        class UserRepository {
            <<interface>>
            +findByEmail(String) Optional~User~
            +existsByEmail(String) Boolean
        }
    }

    %% ==========================================
    %% SERVICE MANAGEMENT (CATALOG & DISCOVERY)
    %% ==========================================
    namespace ServiceManagement {
        class ServiceController {
            -ServiceOperations serviceOps
            +discoverServices(FilterCriteria, Pageable) ResponseEntity~ApiResponse~
            +getServiceById(String) ResponseEntity~ApiResponse~
            +createService(ServiceRequest) ResponseEntity~ApiResponse~
            +updateService(String, ServiceRequest) ResponseEntity~ApiResponse~
            +addReview(String, ReviewRequest) ResponseEntity~ApiResponse~
        }
        class ServiceOperations {
            <<interface>>
            +discover(FilterCriteria, Pageable) Page~ServiceDocument~
            +findById(String) ServiceDocument
            +saveService(ServiceDocument) ServiceDocument
            +addServiceReview(String, Review) void
        }
        class ServiceOperationsImpl {
            -ServiceMongoRepository mongoRepo
            -ServiceElasticRepository elasticRepo
            -RedisTemplate redisTemplate
            -Boolean elasticEnabled
            +discover(FilterCriteria, Pageable) Page~ServiceDocument~
            +findById(String) ServiceDocument
            +saveService(ServiceDocument) ServiceDocument
        }
        class ServiceDocument {
            +String id
            +String name
            +String description
            +ServiceCategory category
            +String location
            +Double pricePerSlot
            +Integer capacity
            +List~String~ images
            +List~String~ amenities
            +Double averageRating
            +Integer reviewCount
            +List~Review~ reviews
        }
        class Review {
            +String id
            +String userId
            +String userName
            +Double rating
            +String comment
            +Instant createdAt
        }
        class ServiceMongoRepository {
            <<interface>>
            +findByCategoryAndLocation(String, String, Pageable) Page~ServiceDocument~
        }
        class ServiceElasticRepository {
            <<interface>>
            +searchByKeywordAndFilters(String, FilterCriteria, Pageable) Page~ServiceDocument~
        }
    }

    %% ==========================================
    %% BOOKING SERVICE (TRANSACTIONS & PAYMENTS)
    %% ==========================================
    namespace BookingService {
        class BookingController {
            -BookingService bookingService
            -PaymentProcessingService paymentService
            +initiateBooking(CreateBookingRequest) ResponseEntity~ApiResponse~
            +confirmPayment(PaymentCallbackRequest) ResponseEntity~ApiResponse~
            +getBookingById(UUID) ResponseEntity~ApiResponse~
            +cancelBooking(UUID, CancelReason) ResponseEntity~ApiResponse~
        }
        class BookingService {
            <<interface>>
            +createBooking(CreateBookingRequest) BookingResponse
            +confirmBooking(UUID, String) BookingResponse
            +cancelBooking(UUID, String) void
            +checkSlotAvailability(String, LocalDate, TimeSlot) Boolean
        }
        class BookingServiceImpl {
            -BookingRepository bookingRepo
            -HallScheduleRepository scheduleRepo
            -OutboxEventRepository outboxRepo
            -PaymentRepository paymentRepo
            -RedisTemplate redisTemplate
            +createBooking(CreateBookingRequest) BookingResponse
            +confirmBooking(UUID, String) BookingResponse
            +cancelBooking(UUID, String) void
        }
        class Booking {
            +UUID id
            +String userId
            +String serviceId
            +LocalDate eventDate
            +TimeSlot slotType
            +BookingStatus status
            +BigDecimal totalAmount
            +BigDecimal advancePaid
            +Long version
            +Instant createdAt
            +List~BookingAddonItem~ addons
        }
        class HallDaySchedule {
            +Long id
            +String serviceId
            +LocalDate scheduleDate
            +Boolean morningSlotBooked
            +Boolean eveningSlotBooked
            +Boolean fullDayBooked
            +Long version
        }
        class Payment {
            +UUID id
            +UUID bookingId
            +String transactionId
            +BigDecimal amount
            +PaymentStatus status
            +PaymentProvider provider
            +String idempotencyKey
            +Instant createdAt
        }
        class OutboxEvent {
            +UUID id
            +String aggregateType
            +String aggregateId
            +String eventType
            +String payload
            +OutboxStatus status
            +Integer retryCount
            +Instant createdAt
        }
        class OutboxPublisherScheduler {
            -OutboxEventRepository outboxRepo
            -KafkaTemplate kafkaTemplate
            +publishPendingOutboxEvents() void
        }
        class BookingRepository {
            <<interface>>
            +findByIdAndUserId(UUID, String) Optional~Booking~
            +save(Booking) Booking
        }
        class HallScheduleRepository {
            <<interface>>
            +findByServiceIdAndScheduleDate(String, LocalDate) Optional~HallDaySchedule~
        }
    }

    %% ==========================================
    %% NOTIFICATION SERVICE
    %% ==========================================
    namespace NotificationService {
        class BookingEventConsumer {
            -NotificationService notificationService
            +handleBookingEvents(ConsumerRecord, Acknowledgment) void
        }
        class NotificationService {
            <<interface>>
            +sendInAppNotification(NotificationPayload) void
            +sendEmailNotification(EmailPayload) void
            +getUnreadCount(String) Long
        }
        class Notification {
            +String id
            +String userId
            +String title
            +String message
            +NotificationType type
            +Boolean read
            +Instant createdAt
        }
        class NotificationRepository {
            <<interface>>
            +findByUserIdOrderByCreatedAtDesc(String, Pageable) Page~Notification~
            +countByUserIdAndReadFalse(String) Long
        }
    }

    %% ==========================================
    %% RELATIONSHIPS
    %% ==========================================
    AuthController ..> AuthService : invokes
    AuthServiceImpl ..|> AuthService : implements
    AuthServiceImpl --> UserRepository : queries
    AuthServiceImpl --> User : manages
    AuthServiceImpl --> JwtUtil : uses

    ServiceController ..> ServiceOperations : invokes
    ServiceOperationsImpl ..|> ServiceOperations : implements
    ServiceOperationsImpl --> ServiceMongoRepository : queries
    ServiceOperationsImpl --> ServiceElasticRepository : queries
    ServiceDocument *-- Review : contains
    ServiceOperationsImpl --> ServiceDocument : manages

    BookingController ..> BookingService : invokes
    BookingServiceImpl ..|> BookingService : implements
    BookingServiceImpl --> BookingRepository : persists
    BookingServiceImpl --> HallScheduleRepository : locks & reserves
    BookingServiceImpl --> OutboxEvent : writes (Transactional Outbox)
    BookingServiceImpl --> Payment : records
    Booking *-- HallDaySchedule : validates against
    Booking *-- Payment : links
    OutboxPublisherScheduler --> OutboxEvent : polls & publishes

    BookingEventConsumer ..> NotificationService : delegates
    BookingEventConsumer --> OutboxEvent : consumes Kafka payload
    NotificationService --> NotificationRepository : persists
    NotificationRepository --> Notification : manages
```

---

## 3. Detailed Component Architecture Breakdown

### 3.1 Concurrency & ACID Integrity (Booking Service)
- **Two-Phase Slot Validation**:
  1. **Distributed Lock (Redis)**: Short-lived lock (`SET key val NX EX 5`) while checking slot availability to serialize rapid concurrent checkouts for the exact same venue date.
  2. **Optimistic Locking (`@Version`)**: Both `Booking` and `HallDaySchedule` entities maintain a numeric `@Version` column in PostgreSQL. If two transactions clear the Redis check simultaneously, PostgreSQL detects the concurrent commit and throws an `OptimisticLockingFailureException`.
- **Transactional Outbox Pattern**:
  1. The business write (`INSERT INTO bookings`) and the event write (`INSERT INTO outbox_events`) occur within the same ACID database transaction `@Transactional(isolation = Isolation.READ_COMMITTED)`.
  2. The background worker `OutboxPublisherScheduler` polls uncommitted outbox rows with `SELECT ... FOR UPDATE SKIP LOCKED` and publishes them to Kafka with manual commit acknowledgments.

### 3.2 Resilience & Gateway Patterns
- **Token Bucket Rate Limiting**: Implemented via Redis Scripting in `api-gateway` enforcing per-user (`auth-capacity: 25`, `general-capacity: 120`) sliding windows.
- **Circuit Breakers**: Resilience4j circuit breakers wrap all cross-service HTTP calls with fallback triggers when downstream microservice error rate exceeds 50% or latency exceeds SLA boundaries.

### 3.3 Dynamic Fallback Architecture (Elasticsearch & Mongo)
- When `elastic.enabled=false`, Spring dynamically registers standard Mongo queries for catalog searches.
- When `elastic.enabled=true`, queries are routed to Elasticsearch for typo-tolerant fuzzy matching and geospatial radius searches, with Mongo acting as the primary transactional system-of-record.
