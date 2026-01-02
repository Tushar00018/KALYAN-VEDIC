package com.service.serviceMgmt.service;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.mappers.ServiceMapper;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.producers.ServiceProducer;
import com.service.serviceMgmt.repository.ResourceRepo;
import com.service.serviceMgmt.repository.ServiceElasticRepo;
import com.service.serviceMgmt.repository.ServiceRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceApplicationService {

    private final ServiceRepo serviceRepo;
    private final ResourceRepo resourceRepo;
    private final ServiceProducer serviceProducer;
    private final CloudinaryService cloudinaryService;
    private final ServiceElasticRepo serviceElasticRepo;

    public ResponseEntity<ApiResponse<ServiceDTO>> createService(ServiceDAO service) {
        ServiceDocument serviceDocument = serviceRepo.save(ServiceMapper.toServiceDaoToDoc(service));
        serviceProducer.publishServiceDocumentEvent(serviceDocument);

        ApiResponse<ServiceDTO> response = ApiResponse.<ServiceDTO>builder()
                .success(Boolean.TRUE)
                .message("Service created successfully")
                .data(ServiceDTO.toServiceDocToDto(serviceDocument))
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public ResponseEntity<ApiResponse<ServiceResource>> uploadImages(List<MultipartFile> files) {
        List<MultipartFile> images =
                Optional.ofNullable(files)
                        .orElseThrow(() -> new BusinessException(
                                "IMAGES_REQUIRED", "At least one image is required"));

        List<MultipartFile> imageFormData = images.stream()
                .filter(file -> {
                    boolean isImage = Objects.requireNonNull(file.getContentType()).startsWith("image/");
                    boolean isLessThan5MB = file.getSize() < 5252880;
                    return !file.isEmpty() && isImage && isLessThan5MB;
                }).toList();

        if (imageFormData.isEmpty()) {
            throw new BusinessException("INVALID_IMAGE", "Upload valid images");
        }

        List<String> imageUrls = imageFormData.stream()
                .map(file -> {
                    try {
                        String URL = cloudinaryService.uploadImage(file);
                        log.info(
                                "File '{}' uploaded successfully to cloud storage",
                                file.getOriginalFilename()
                        );
                        return URL;
                    } catch (IOException exception) {
                        log.error("IMAGE UPLOAD FAILED: {}", exception.getMessage());
                        throw new BusinessException("UPLOAD_FAILED", "Failed to upload image");
                    }
                }).toList();

        ServiceResource serviceResource  = new ServiceResource();
        serviceResource.setImages(imageUrls);
        ServiceResource resource = resourceRepo.save(serviceResource);

        ApiResponse<ServiceResource> response = ApiResponse.<ServiceResource>builder()
                .success(Boolean.TRUE)
                .message("Resource created successfully")
                .data(resource)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public ResponseEntity<ApiResponse<Iterable<ServiceIndex>>> getServices() {
        Iterable<ServiceIndex> services = serviceElasticRepo.findAll();
        ApiResponse<Iterable<ServiceIndex>> response = ApiResponse.<Iterable<ServiceIndex>>builder()
                .success(Boolean.TRUE)
                .message("Fetched all services successfully")
                .data(services)
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
