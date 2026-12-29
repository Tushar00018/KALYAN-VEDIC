package com.service.serviceMgmt.controller;

import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ReviewRequest;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.enums.ServiceCategory;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.filter.RequestIdentityResolver;
import com.service.serviceMgmt.model.Audit;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.service.ServiceApplicationService;
import com.common.common_module.resilience.CircuitBreakerExecutor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/service")
@RequiredArgsConstructor
@Tag(name = "Venues & Event Services", description = "Discovery, filtering, management, media uploads, and reviews")
public class ServiceController {

    private final ServiceApplicationService serviceApplicationService;
    private final RequestIdentityResolver identityResolver;
    private final CircuitBreakerExecutor circuitBreakerExecutor;

    @Operation(summary = "List all active services")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> getIndexedServices() {
        ApiResponse<List<ServiceDTO>> response = ApiResponse.<List<ServiceDTO>>builder()
                .success(Boolean.TRUE)
                .message("Fetched all services successfully")
                .data(serviceApplicationService.getServices())
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @Operation(summary = "Discover convention halls and event services with pagination, filtering, and sorting")
    @GetMapping("/discover")
    public ResponseEntity<ApiResponse<PagedResponse<ServiceDTO>>> discoverServices(
            @RequestParam(required = false) ServiceCategory category,
            @RequestParam(required = false) ServiceType serviceType,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) Integer maxCapacity,
            @RequestParam(required = false) Float minPrice,
            @RequestParam(required = false) Float maxPrice,
            @RequestParam(required = false) String facility,
            @RequestParam(required = false) String ownerId,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        PagedResponse<ServiceDTO> paged = serviceApplicationService.discoverServices(
                category, serviceType, city, search, minCapacity, maxCapacity,
                minPrice, maxPrice, facility, ownerId, status, sortBy, sortDir, page, size
        );
        return ResponseEntity.ok(ApiResponse.<PagedResponse<ServiceDTO>>builder()
                .success(Boolean.TRUE)
                .message("Discovered services successfully")
                .data(paged)
                .build());
    }

    public ResponseEntity<ApiResponse<PagedResponse<ServiceDTO>>> discoverServicesFallback(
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
            int size,
            Throwable ex
    ) {
        log.warn("Circuit breaker fallback triggered for GET /service/discover (page={}, size={}, city={}): {}",
                page, size, city, ex.getMessage());
        PagedResponse<ServiceDTO> emptyPage = PagedResponse.<ServiceDTO>builder()
                .content(List.of())
                .page(page)
                .size(size)
                .totalElements(0)
                .totalPages(0)
                .last(true)
                .build();
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.<PagedResponse<ServiceDTO>>builder()
                        .success(Boolean.FALSE)
                        .message("Service discovery is temporarily unavailable. Please try again shortly.")
                        .data(emptyPage)
                        .build());
    }

    @Operation(summary = "Get service or convention hall details by ID")
    @GetMapping("/id/{id}")
    public ResponseEntity<ApiResponse<ServiceDTO>> getServiceById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.<ServiceDTO>builder()
                .success(Boolean.TRUE)
                .message("Service details fetched successfully")
                .data(serviceApplicationService.getServiceById(id))
                .build());
    }

    @Operation(summary = "Create a new convention hall or event service (Provider/Admin)")
    @PostMapping
    public ResponseEntity<ApiResponse<ServiceDTO>> addService(
            HttpServletRequest request,
            @Valid @RequestBody ServiceDAO service) {
        var identity = identityResolver.requireProviderOrAdmin(request);
        return serviceApplicationService.createService(service, identity.userId());
    }

    @Operation(summary = "Update a service or convention hall (Owner Provider/Admin)")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDTO>> updateService(
            HttpServletRequest request,
            @PathVariable String id,
            @Valid @RequestBody ServiceDAO service) {
        var identity = identityResolver.requireProviderOrAdmin(request);
        return serviceApplicationService.updateService(id, service, identity.userId(), identity.role());
    }

    @Operation(summary = "Soft-delete a service or convention hall (Owner Provider/Admin)")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteService(
            HttpServletRequest request,
            @PathVariable String id) {
        var identity = identityResolver.requireProviderOrAdmin(request);
        return serviceApplicationService.deleteService(id, identity.userId(), identity.role());
    }

    @Operation(summary = "Autocomplete search for service names")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<String>>> searchService(@RequestParam String search) {
        return serviceApplicationService.getServicesBySearchText(search);
    }

    @Operation(summary = "Search services by name")
    @GetMapping("/{serviceName}")
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> searchServiceByName(@PathVariable String serviceName) {
        List<ServiceDTO> serviceList = serviceApplicationService.searchServiceByName(serviceName);
        ApiResponse<List<ServiceDTO>> response = ApiResponse.<List<ServiceDTO>>builder()
                .success(Boolean.TRUE)
                .message("List of services for Service name: " + serviceName)
                .data(serviceList)
                .build();

        log.info("Found {} services for name: {}", serviceList.size(), serviceName);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Upload validated images to Cloudinary (Provider/Admin)")
    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ServiceResource>> uploadImages(
            HttpServletRequest request,
            @ModelAttribute List<MultipartFile> files) {
        identityResolver.requireProviderOrAdmin(request);
        return serviceApplicationService.uploadImages(files);
    }

    @Operation(summary = "Sync MongoDB data into Elasticsearch (Admin only)")
    @GetMapping("/loadElasticData")
    public ResponseEntity<Void> loadElasticData(HttpServletRequest request) {
        identityResolver.requireAdmin(request);
        serviceApplicationService.loadElasticData();
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Record user audit/view log")
    @PostMapping("/audit")
    public ResponseEntity<ApiResponse<Audit>> insertAudit(
            HttpServletRequest request,
            @RequestBody Audit audit) {
        identityResolver.resolveOptional(request).ifPresent(id -> audit.setUserId(id.userId()));
        return serviceApplicationService.insertAuditLogs(audit);
    }

    @Operation(summary = "Get recently viewed services for authenticated user")
    @GetMapping("/recent-viewed")
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> getCurrentUserRecentViewed(HttpServletRequest request) {
        var identity = identityResolver.requireAuthenticated(request);
        return ResponseEntity.ok(ApiResponse.<List<ServiceDTO>>builder()
                .success(true)
                .message("Recently viewed Services")
                .data(serviceApplicationService.getAllAudits(identity.userId()))
                .build());
    }

    @Operation(summary = "Get recently viewed services by userId (BOLA-protected)")
    @GetMapping("/recent-viewed/{userId}")
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> getAuditData(
            HttpServletRequest request,
            @PathVariable String userId) {
        var identity = identityResolver.requireAuthenticated(request);
        if (!identity.userId().equals(userId) && !"ADMIN".equalsIgnoreCase(identity.role())) {
            throw new ForbiddenException("Cannot access another user's view history");
        }
        ApiResponse<List<ServiceDTO>> response = ApiResponse.<List<ServiceDTO>>builder()
                .success(true)
                .message("Recently viewed Services")
                .data(serviceApplicationService.getAllAudits(userId))
                .build();
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Submit a review and rating for a venue or service")
    @PostMapping("/{serviceId}/reviews")
    public ResponseEntity<ApiResponse<Review>> addReview(
            HttpServletRequest request,
            @PathVariable String serviceId,
            @Valid @RequestBody ReviewRequest reviewRequest) {
        var identity = identityResolver.requireAuthenticated(request);
        Review created = serviceApplicationService.addReview(
                serviceId, identity.userId(), identity.email(), reviewRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<Review>builder()
                .success(Boolean.TRUE)
                .message("Review submitted successfully")
                .data(created)
                .build());
    }

    @Operation(summary = "List paginated reviews for a venue or service")
    @GetMapping("/{serviceId}/reviews")
    public ResponseEntity<ApiResponse<PagedResponse<Review>>> getReviews(
            @PathVariable String serviceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.<PagedResponse<Review>>builder()
                .success(Boolean.TRUE)
                .message("Reviews fetched successfully")
                .data(serviceApplicationService.getReviews(serviceId, page, size))
                .build());
    }
}
