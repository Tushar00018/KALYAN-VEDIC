package com.service.serviceMgmt.service;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.ResourceNotFoundException;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ReviewRequest;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.producers.ServiceProducer;
import com.service.serviceMgmt.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ServiceApplicationService.
 *
 * <p>Elasticsearch repos and operations are injected as empty Optionals, simulating
 * the ELASTIC_ENABLED=false production mode where all ES beans are absent.
 * Every ES-dependent path in the service falls back to MongoDB in this configuration.
 */
@ExtendWith(MockitoExtension.class)
class ServiceApplicationServiceTest {

    @Mock private AuditRepo auditRepo;
    @Mock private ServiceRepo serviceRepo;
    @Mock private ResourceRepo resourceRepo;
    @Mock private ReviewRepo reviewRepo;
    @Mock private ServiceProducer serviceProducer;
    @Mock private CloudinaryService cloudinaryService;
    @Mock private MongoTemplate mongoTemplate;

    private ServiceApplicationService service;

    @BeforeEach
    void setUp() {
        // ES beans are absent (elastic.enabled=false) — pass empty Optionals
        service = new ServiceApplicationService(
                auditRepo, serviceRepo, resourceRepo, reviewRepo,
                serviceProducer, cloudinaryService, mongoTemplate,
                Optional.empty(),   // auditElasticRepo
                Optional.empty(),   // serviceElasticRepo
                Optional.empty()    // elasticsearchOperations
        );
    }

    @Test
    void createServiceShouldSetOwnerIdAndPreserveFacilities() {
        ServiceResource res = new ServiceResource();
        res.setId("res-1");
        res.setImages(List.of("https://cdn.example.com/hall.jpg"));

        when(resourceRepo.findById("res-1")).thenReturn(Optional.of(res));
        when(serviceRepo.save(any(ServiceDocument.class))).thenAnswer(inv -> {
            ServiceDocument d = inv.getArgument(0);
            d.setId("svc-1");
            return d;
        });

        ServiceDAO dao = new ServiceDAO();
        dao.setServiceName("Vedic Grand Hall");
        dao.setServiceType(ServiceType.LARGE_HALL);
        dao.setStatus(Status.ACTIVE);
        dao.setMinCapacity(100);
        dao.setMaxCapacity(800);
        dao.setDescription("Spacious AC convention hall");
        dao.setResource("res-1");
        dao.setPrice(5000f);
        dao.setAddress("MG Road, Bengaluru");
        dao.setLatitude(12.97f);
        dao.setLongitude(77.59f);
        dao.setFacilities(List.of("AC", "Parking", "Stage"));

        var result = service.createService(dao, "provider-1");
        assertEquals(201, result.getStatusCode().value());
        assertEquals("provider-1", result.getBody().getData().getOwnerId());
        assertEquals("Bengaluru", result.getBody().getData().getCity());
        assertEquals(List.of("AC", "Parking", "Stage"), result.getBody().getData().getFacilities());
    }

    @Test
    void updateServiceShouldEnforceOwnership() {
        ServiceDocument existing = new ServiceDocument();
        existing.setId("svc-1");
        existing.setOwnerId("provider-owner");

        when(serviceRepo.findById("svc-1")).thenReturn(Optional.of(existing));

        ServiceDAO dao = new ServiceDAO();
        dao.setResource("res-1");

        assertThrows(ForbiddenException.class, () ->
                service.updateService("svc-1", dao, "other-provider", "PROVIDER"));
    }

    @Test
    void uploadImagesShouldRejectSpoofedNonImagePayload() {
        MockMultipartFile fakePng = new MockMultipartFile(
                "files", "exploit.png", "image/png", "not-actually-a-png-header".getBytes());

        assertThrows(BusinessException.class, () -> service.uploadImages(List.of(fakePng)));
    }

    @Test
    void uploadImagesShouldAcceptValidPngSignature() throws Exception {
        byte[] pngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
        MockMultipartFile validPng = new MockMultipartFile("files", "hall.png", "image/png", pngHeader);

        when(cloudinaryService.uploadImage(any())).thenReturn("https://cdn.example.com/hall.png");
        when(resourceRepo.save(any(ServiceResource.class))).thenAnswer(inv -> {
            ServiceResource r = inv.getArgument(0);
            r.setId("res-99");
            return r;
        });

        var res = service.uploadImages(List.of(validPng));
        assertEquals(201, res.getStatusCode().value());
        assertEquals("res-99", res.getBody().getData().getId());
    }

    @Test
    void addReviewShouldUpdateAverageRatingAndCount() {
        ServiceDocument doc = new ServiceDocument();
        doc.setId("svc-1");
        doc.setStatus(Status.ACTIVE);

        when(serviceRepo.findById("svc-1")).thenReturn(Optional.of(doc));
        when(reviewRepo.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        Review r1 = new Review(); r1.setRating(5);
        Review r2 = new Review(); r2.setRating(4);
        when(reviewRepo.findByServiceId("svc-1")).thenReturn(List.of(r1, r2));
        when(serviceRepo.save(any(ServiceDocument.class))).thenAnswer(inv -> inv.getArgument(0));

        Review saved = service.addReview("svc-1", "u-1", "Asha", new ReviewRequest(5, "Wonderful venue!"));
        assertEquals(5, saved.getRating());
        assertEquals(4.5, doc.getAverageRating());
        assertEquals(2, doc.getReviewCount());
    }

    @Test
    void getServiceByIdShouldThrow404ForDeletedService() {
        ServiceDocument deleted = new ServiceDocument();
        deleted.setId("svc-del");
        deleted.setStatus(Status.DELETED);

        when(serviceRepo.findById("svc-del")).thenReturn(Optional.of(deleted));

        assertThrows(ResourceNotFoundException.class, () -> service.getServiceById("svc-del"));
    }
}
