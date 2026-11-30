package com.service.serviceMgmt.service;

import co.elastic.clients.elasticsearch._types.query_dsl.QueryBuilders;
import com.common.common_module.exception.BusinessException;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.ResourceNotFoundException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ReviewRequest;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.enums.ServiceCategory;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.indices.AuditIndex;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.mappers.ServiceMapper;
import com.service.serviceMgmt.model.Audit;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.producers.ServiceProducer;
import com.service.serviceMgmt.repository.AuditElasticRepo;
import com.service.serviceMgmt.repository.AuditRepo;
import com.service.serviceMgmt.repository.ResourceRepo;
import com.service.serviceMgmt.repository.ReviewRepo;
import com.service.serviceMgmt.repository.ServiceElasticRepo;
import com.service.serviceMgmt.repository.ServiceRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Slf4j
@Service
public class ServiceApplicationService {

    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final int MAX_IMAGES_PER_UPLOAD = 10;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of("image/jpeg", "image/jpg", "image/png", "image/webp");

    private final AuditRepo auditRepo;
    private final ServiceRepo serviceRepo;
    private final ResourceRepo resourceRepo;
    private final ReviewRepo reviewRepo;
    private final ServiceProducer serviceProducer;
    private final CloudinaryService cloudinaryService;
    private final MongoTemplate mongoTemplate;

    // Optional ES beans — only present when elastic.enabled=true
    private final Optional<AuditElasticRepo> auditElasticRepo;
    private final Optional<ServiceElasticRepo> serviceElasticRepo;
    private final Optional<ElasticsearchOperations> elasticsearchOperations;

    @Autowired
    public ServiceApplicationService(
            AuditRepo auditRepo,
            ServiceRepo serviceRepo,
            ResourceRepo resourceRepo,
            ReviewRepo reviewRepo,
            ServiceProducer serviceProducer,
            CloudinaryService cloudinaryService,
            MongoTemplate mongoTemplate,
            Optional<AuditElasticRepo> auditElasticRepo,
            Optional<ServiceElasticRepo> serviceElasticRepo,
            Optional<ElasticsearchOperations> elasticsearchOperations
    ) {
        this.auditRepo = auditRepo;
        this.serviceRepo = serviceRepo;
        this.resourceRepo = resourceRepo;
        this.reviewRepo = reviewRepo;
        this.serviceProducer = serviceProducer;
        this.cloudinaryService = cloudinaryService;
        this.mongoTemplate = mongoTemplate;
        this.auditElasticRepo = auditElasticRepo;
        this.serviceElasticRepo = serviceElasticRepo;
        this.elasticsearchOperations = elasticsearchOperations;

        if (elasticsearchOperations.isPresent()) {
            log.info("Elasticsearch is ENABLED — search will use Elasticsearch with MongoDB fallback");
        } else {
            log.info("Elasticsearch is DISABLED — all search and indexing will use MongoDB only");
        }
    }

    @Caching(evict = {
            @CacheEvict(value = "services", key = "'all'"),
            @CacheEvict(value = "service", allEntries = true)
    })
    public ResponseEntity<ApiResponse<ServiceDTO>> createService(ServiceDAO service, String ownerId) {
        ServiceResource resource = resourceRepo.findById(service.getResource())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND",
                        "Image resource not found for ID: " + service.getResource()));

        ServiceDocument doc = ServiceMapper.toServiceDaoToDoc(service);
        doc.setOwnerId(ownerId);
        doc.setResource(resource);
        if (doc.getCity() == null || doc.getCity().isBlank()) {
            doc.setCity(extractCityFallback(doc.getAddress()));
        }

        ServiceDocument saved = serviceRepo.save(doc);
        publishEventSafely(saved);

        ApiResponse<ServiceDTO> response = ApiResponse.<ServiceDTO>builder()
                .success(Boolean.TRUE)
                .message("Service created successfully")
                .data(ServiceDTO.toServiceDocToDto(saved))
                .build();
        log.info("Service created successfully: id={}, ownerId={}", saved.getId(), ownerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Caching(evict = {
            @CacheEvict(value = "services", key = "'all'"),
            @CacheEvict(value = "serviceById", key = "#id"),
            @CacheEvict(value = "service", allEntries = true)
    })
    public ResponseEntity<ApiResponse<ServiceDTO>> updateService(
            String id,
            ServiceDAO request,
            String requesterId,
            String requesterRole
    ) {
        ServiceDocument existing = serviceRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found: " + id));

        enforceOwnership(existing, requesterId, requesterRole);

        ServiceResource resource = resourceRepo.findById(request.getResource())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND",
                        "Image resource not found for ID: " + request.getResource()));

        existing.setServiceName(request.getServiceName());
        existing.setServiceType(request.getServiceType());
        existing.setStatus(request.getStatus());
        existing.setMinCapacity(request.getMinCapacity());
        existing.setMaxCapacity(request.getMaxCapacity());
        existing.setDescription(request.getDescription());
        existing.setResource(resource);
        existing.setPrice(request.getPrice());
        existing.setPriceUnit(request.getPriceUnit() != null ? request.getPriceUnit() : existing.getPriceUnit());
        existing.setAddress(request.getAddress());
        existing.setCity(request.getCity() != null && !request.getCity().isBlank()
                ? request.getCity() : extractCityFallback(request.getAddress()));
        existing.setLatitude(request.getLatitude());
        existing.setLongitude(request.getLongitude());
        existing.setFacilities(request.getFacilities());
        existing.setData(request.getData());

        ServiceDocument saved = serviceRepo.save(existing);
        publishEventSafely(saved);

        return ResponseEntity.ok(ApiResponse.<ServiceDTO>builder()
                .success(Boolean.TRUE)
                .message("Service updated successfully")
                .data(ServiceDTO.toServiceDocToDto(saved))
                .build());
    }

    @Caching(evict = {
            @CacheEvict(value = "services", key = "'all'"),
            @CacheEvict(value = "serviceById", key = "#id"),
            @CacheEvict(value = "service", allEntries = true)
    })
    public ResponseEntity<ApiResponse<Void>> deleteService(String id, String requesterId, String requesterRole) {
        ServiceDocument existing = serviceRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found: " + id));

        enforceOwnership(existing, requesterId, requesterRole);

        existing.setStatus(Status.DELETED);
        ServiceDocument saved = serviceRepo.save(existing);
        publishEventSafely(saved);

        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(Boolean.TRUE)
                .message("Service deleted successfully")
                .build());
    }

    public ResponseEntity<ApiResponse<ServiceResource>> uploadImages(List<MultipartFile> files) {
        List<MultipartFile> images = Optional.ofNullable(files)
                .filter(list -> !list.isEmpty())
                .orElseThrow(() -> new BusinessException("IMAGES_REQUIRED", "At least one image is required"));

        if (images.size() > MAX_IMAGES_PER_UPLOAD) {
            throw new BusinessException("TOO_MANY_IMAGES", "Maximum " + MAX_IMAGES_PER_UPLOAD + " images allowed");
        }

        List<MultipartFile> validImages = images.stream()
                .filter(this::isValidImageFile)
                .toList();

        if (validImages.isEmpty() || validImages.size() != images.size()) {
            throw new BusinessException("INVALID_IMAGE", "Upload valid JPEG, PNG, or WEBP images under 5MB");
        }

        List<String> imageUrls = validImages.stream()
                .map(file -> {
                    try {
                        String url = cloudinaryService.uploadImage(file);
                        log.info("File '{}' uploaded successfully to cloud storage", file.getOriginalFilename());
                        return url;
                    } catch (IOException exception) {
                        log.error("IMAGE UPLOAD FAILED: {}", exception.getMessage());
                        throw new BusinessException("UPLOAD_FAILED", "Failed to upload image");
                    }
                }).toList();

        ServiceResource serviceResource = new ServiceResource();
        serviceResource.setImages(imageUrls);
        ServiceResource resource = resourceRepo.save(serviceResource);

        ApiResponse<ServiceResource> response = ApiResponse.<ServiceResource>builder()
                .success(Boolean.TRUE)
                .message("Resource created successfully")
                .data(resource)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Cacheable(value = "services", key = "'all'")
    public List<ServiceDTO> getServices() {
        List<ServiceDocument> mongoDocs = serviceRepo.findByStatus(Status.ACTIVE);
        if (!mongoDocs.isEmpty()) {
            return mongoDocs.stream()
                    .map(ServiceDTO::toServiceDocToDto)
                    .toList();
        }
        return serviceElasticRepo
                .map(repo -> StreamSupport.stream(repo.findAll().spliterator(), false)
                        .map(idx -> ServiceDTO.toServiceDocToDto(ServiceMapper.toServiceIndexToDoc(idx)))
                        .toList())
                .orElse(List.of());
    }

    @Cacheable(value = "serviceById", key = "#id")
    public ServiceDTO getServiceById(String id) {
        ServiceDocument doc = serviceRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found for ID: " + id));
        if (doc.getStatus() == Status.DELETED) {
            throw new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found for ID: " + id);
        }
        return ServiceDTO.toServiceDocToDto(doc);
    }

    public PagedResponse<ServiceDTO> discoverServices(
            ServiceCategory category,
            ServiceType serviceType,
            String city,
            String search,
            Integer minCapacity,
            Integer maxCapacity,
            Float minPrice,
            Float maxPrice,
            String facility,
            String ownerId,
            Status status,
            String sortBy,
            String sortDir,
            int page,
            int size
    ) {
        long start = System.currentTimeMillis();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);

        List<Criteria> criteriaList = new ArrayList<>();
        Status effectiveStatus = status != null ? status : Status.ACTIVE;
        if (ownerId == null || ownerId.isBlank()) {
            criteriaList.add(Criteria.where("status").is(effectiveStatus));
        } else {
            criteriaList.add(Criteria.where("ownerId").is(ownerId));
            criteriaList.add(Criteria.where("status").ne(Status.DELETED));
        }

        if (serviceType != null) {
            criteriaList.add(Criteria.where("serviceType").is(serviceType));
        } else if (category != null) {
            List<ServiceType> matchingTypes = Arrays.stream(ServiceType.values())
                    .filter(t -> t.getCategory() == category)
                    .toList();
            criteriaList.add(Criteria.where("serviceType").in(matchingTypes));
        }

        if (city != null && !city.isBlank()) {
            String escaped = Pattern.quote(city.trim());
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("city").regex(escaped, "i"),
                    Criteria.where("address").regex(escaped, "i")
            ));
        }

        if (search != null && !search.isBlank()) {
            String escaped = Pattern.quote(search.trim());
            criteriaList.add(new Criteria().orOperator(
                    Criteria.where("serviceName").regex(escaped, "i"),
                    Criteria.where("description").regex(escaped, "i"),
                    Criteria.where("address").regex(escaped, "i"),
                    Criteria.where("city").regex(escaped, "i")
            ));
        }

        if (minCapacity != null) {
            criteriaList.add(Criteria.where("maxCapacity").gte(minCapacity));
        }
        if (maxCapacity != null) {
            criteriaList.add(Criteria.where("minCapacity").lte(maxCapacity));
        }
        if (minPrice != null) {
            criteriaList.add(Criteria.where("price").gte(minPrice));
        }
        if (maxPrice != null) {
            criteriaList.add(Criteria.where("price").lte(maxPrice));
        }
        if (facility != null && !facility.isBlank()) {
            criteriaList.add(Criteria.where("facilities").regex(Pattern.quote(facility.trim()), "i"));
        }
long second = System.currentTimeMillis();
        Query query = new Query();
        if (!criteriaList.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteriaList.toArray(new Criteria[0])));
        }
long third = System.currentTimeMillis();
        long total = mongoTemplate.count(query, ServiceDocument.class);
        long fourth = System.currentTimeMillis();

        String safeSortField = switch (sortBy != null ? sortBy : "createdAt") {
            case "price", "averageRating", "maxCapacity", "serviceName" -> sortBy;
            default -> "createdAt";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortField));
        query.with(pageable);

        List<ServiceDTO> items = mongoTemplate.find(query, ServiceDocument.class).stream()
                .map(ServiceDTO::toServiceDocToDto)
                .toList();
        long fifth = System.currentTimeMillis();

log.info("START DATE: {} 1", start);
log.info("START DATE: {} 2", second);
log.info("START DATE: {} 3", third);
log.info("START DATE: {} 4", fourth);
log.info("START DATE: {} 5", fifth);
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return PagedResponse.<ServiceDTO>builder()
                .content(items)
                .page(safePage)
                .size(safeSize)
                .totalElements(total)
                .totalPages(totalPages)
                .first(safePage == 0)
                .last(safePage + 1 >= totalPages)
                .build();
    }

    public ResponseEntity<ApiResponse<List<String>>> getServicesBySearchText(String search) {
        if (search == null || search.isBlank()) {
            return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                    .success(Boolean.TRUE)
                    .message("Empty search query")
                    .data(List.of())
                    .build());
        }

        // Attempt Elasticsearch if enabled
        if (elasticsearchOperations.isPresent()) {
            try {
                co.elastic.clients.elasticsearch._types.query_dsl.Query query = QueryBuilders.bool(b -> b
                        .must(m -> m
                                .multiMatch(mm -> mm
                                        .query(search)
                                        .fields("serviceName", "serviceType.autocomplete")
                                )
                        )
                        .filter(f -> f
                                .term(t -> t
                                        .field("status.keyword")
                                        .value("ACTIVE")
                                )
                        )
                );

                NativeQuery nativeQuery = NativeQuery.builder()
                        .withQuery(query)
                        .withMaxResults(10)
                        .build();

                List<String> searchResult = elasticsearchOperations.get().search(nativeQuery, ServiceIndex.class)
                        .stream()
                        .map(hit -> hit.getContent().getServiceName())
                        .distinct()
                        .toList();

                return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                        .success(Boolean.TRUE)
                        .message("Service names based on text: " + search)
                        .data(searchResult)
                        .build());
            } catch (Exception ex) {
                log.warn("Elasticsearch search failed for query='{}'; falling back to MongoDB: {}", search, ex.getMessage());
            }
        }

        // MongoDB fallback (always used when ES is disabled or fails)
        Query fallback = new Query(new Criteria().andOperator(
                Criteria.where("status").is(Status.ACTIVE),
                Criteria.where("serviceName").regex(Pattern.quote(search.trim()), "i")
        )).limit(10);
        List<String> fallbackNames = mongoTemplate.find(fallback, ServiceDocument.class).stream()
                .map(ServiceDocument::getServiceName)
                .distinct()
                .toList();
        return ResponseEntity.ok(ApiResponse.<List<String>>builder()
                .success(Boolean.TRUE)
                .message("Service names based on text: " + search)
                .data(fallbackNames)
                .build());
    }

    @CacheEvict(value = "audits", key = "#audit.userId")
    public ResponseEntity<ApiResponse<Audit>> insertAuditLogs(Audit audit) {
        Audit insertedAudit = auditRepo.save(audit);
        auditElasticRepo.ifPresent(repo -> {
            try {
                repo.save(ServiceMapper.auditDocToIndex(insertedAudit));
            } catch (Exception ex) {
                log.warn("Failed to index audit into Elasticsearch (non-fatal): {}", ex.getMessage());
            }
        });

        ApiResponse<Audit> response = ApiResponse.<Audit>builder()
                .success(Boolean.TRUE)
                .message("Audit created successfully")
                .data(insertedAudit)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public void loadElasticData() {
        if (serviceElasticRepo.isEmpty() || auditElasticRepo.isEmpty()) {
            log.warn("loadElasticData skipped — Elasticsearch is disabled (ELASTIC_ENABLED=false)");
            return;
        }

        List<ServiceDocument> serviceDocuments = serviceRepo.findAll();
        List<Audit> audits = auditRepo.findAll();

        // Batch load resources to eliminate N+1 MongoDB queries
        Set<String> resourceIds = serviceDocuments.stream()
                .map(ServiceDocument::getResource)
                .filter(Objects::nonNull)
                .map(ServiceResource::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, ServiceResource> resourceMap = StreamSupport
                .stream(resourceRepo.findAllById(resourceIds).spliterator(), false)
                .collect(Collectors.toMap(ServiceResource::getId, Function.identity()));

        List<ServiceIndex> serviceIndices = serviceDocuments.stream()
                .map(doc -> {
                    if (doc.getResource() != null && doc.getResource().getId() != null) {
                        ServiceResource resource = resourceMap.get(doc.getResource().getId());
                        if (resource == null) {
                            throw new ResourceNotFoundException("RESOURCE_NOT_FOUND",
                                    "Resource not found for resource ID: " + doc.getResource().getId());
                        }
                        doc.setResource(resource);
                    }
                    return ServiceMapper.toServiceDocToIndex(doc);
                })
                .toList();

        List<AuditIndex> auditIndices = audits.stream()
                .map(ServiceMapper::auditDocToIndex)
                .toList();
        serviceElasticRepo.get().saveAll(serviceIndices);
        auditElasticRepo.get().saveAll(auditIndices);
        log.info("Loaded {} services and {} audits into Elasticsearch", serviceIndices.size(), auditIndices.size());
    }

    @Cacheable(value = "service", key = "#serviceName")
    public List<ServiceDTO> searchServiceByName(String serviceName) {
        if (serviceElasticRepo.isPresent()) {
            try {
                List<ServiceIndex> elasticHits = serviceElasticRepo.get().findByServiceName(serviceName);
                if (!elasticHits.isEmpty()) {
                    return elasticHits.stream()
                            .map(idx -> ServiceDTO.toServiceDocToDto(ServiceMapper.toServiceIndexToDoc(idx)))
                            .toList();
                }
            } catch (Exception ex) {
                log.warn("Elasticsearch lookup failed for name='{}'; falling back to MongoDB: {}", serviceName, ex.getMessage());
            }
        }
        Query query = new Query(new Criteria().andOperator(
                Criteria.where("status").is(Status.ACTIVE),
                Criteria.where("serviceName").regex(Pattern.quote(serviceName.trim()), "i")
        ));
        return mongoTemplate.find(query, ServiceDocument.class).stream()
                .map(ServiceDTO::toServiceDocToDto)
                .toList();
    }

    @Cacheable(value = "audits", key = "#userId")
    public List<ServiceDTO> getAllAudits(String userId) {
        if (auditElasticRepo.isEmpty() || serviceElasticRepo.isEmpty()) {
            log.debug("getAllAudits: Elasticsearch disabled — returning empty recent-viewed list");
            return List.of();
        }

        List<String> serviceIds = StreamSupport
                .stream(auditElasticRepo.get()
                        .findTop10ByUserIdAndTypeOrderByCreatedAtDesc(userId, "SERVICE_VIEW")
                        .spliterator(), false)
                .map(audit -> audit.getMappedData().get("serviceId"))
                .filter(Objects::nonNull)
                .map(Object::toString)
                .distinct()
                .toList();

        if (serviceIds.isEmpty()) {
            return List.of();
        }

        Map<String, ServiceIndex> servicesMap = StreamSupport
                .stream(serviceElasticRepo.get().findAllById(serviceIds).spliterator(), false)
                .collect(Collectors.toMap(ServiceIndex::getId, Function.identity()));

        return serviceIds.stream()
                .map(servicesMap::get)
                .filter(Objects::nonNull)
                .map(serviceIndex -> ServiceDTO.toServiceDocToDto(ServiceMapper.toServiceIndexToDoc(serviceIndex)))
                .toList();
    }

    @Caching(evict = {
            @CacheEvict(value = "serviceById", key = "#serviceId"),
            @CacheEvict(value = "services", key = "'all'")
    })
    public Review addReview(String serviceId, String userId, String userName, ReviewRequest req) {
        ServiceDocument doc = serviceRepo.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("SERVICE_NOT_FOUND", "Service not found: " + serviceId));

        Review review = new Review();
        review.setServiceId(serviceId);
        review.setUserId(userId);
        review.setUserName(userName != null && !userName.isBlank() ? userName : "Verified Guest");
        review.setRating(req.getRating());
        review.setMessage(req.getMessage().trim());
        Review savedReview = reviewRepo.save(review);

        List<Review> allReviews = reviewRepo.findByServiceId(serviceId);
        double avg = allReviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
        doc.setAverageRating(Math.round(avg * 10.0) / 10.0);
        doc.setReviewCount(allReviews.size());
        ServiceDocument savedDoc = serviceRepo.save(doc);
        publishEventSafely(savedDoc);

        return savedReview;
    }

    public PagedResponse<Review> getReviews(String serviceId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<Review> reviewPage = reviewRepo.findByServiceIdOrderByCreatedAtDesc(
                serviceId, PageRequest.of(safePage, safeSize));
        return PagedResponse.<Review>builder()
                .content(reviewPage.getContent())
                .page(reviewPage.getNumber())
                .size(reviewPage.getSize())
                .totalElements(reviewPage.getTotalElements())
                .totalPages(reviewPage.getTotalPages())
                .first(reviewPage.isFirst())
                .last(reviewPage.isLast())
                .build();
    }

    private void enforceOwnership(ServiceDocument doc, String requesterId, String requesterRole) {
        if ("ADMIN".equalsIgnoreCase(requesterRole)) {
            return;
        }
        if (doc.getOwnerId() != null && !doc.getOwnerId().equals(requesterId)) {
            throw new ForbiddenException("You do not have permission to modify this service");
        }
    }

    private void publishEventSafely(ServiceDocument doc) {
        try {
            serviceProducer.publishServiceDocumentEvent(doc);
        } catch (Exception ex) {
            log.warn("Kafka event publication failed for serviceId={}: {}", doc.getId(), ex.getMessage());
        }
    }

    private String extractCityFallback(String address) {
        if (address == null || address.isBlank()) {
            return "";
        }
        String[] parts = address.split(",");
        return parts.length >= 2 ? parts[parts.length - 1].trim() : address.trim();
    }

    private boolean isValidImageFile(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            return false;
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            return false;
        }
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 12) {
                return false;
            }
            boolean isJpeg = (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            boolean isPng = (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
            boolean isWebp = bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            return isJpeg || isPng || isWebp;
        } catch (IOException ex) {
            return false;
        }
    }
}
