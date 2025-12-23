package com.service.serviceMgmt.service;

import com.common.common_module.exception.BusinessException;
import com.common.common_module.response.ApiResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.mappers.ServiceMapper;
import com.service.serviceMgmt.model.ServiceDocument;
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
    private final ServiceElasticRepo serviceElasticRepo;
    private final CloudinaryService cloudinaryService;

    public ResponseEntity<ApiResponse<ServiceDTO>> createService(ServiceDAO service) {

        List<MultipartFile> images =
                Optional.ofNullable(service.getImages())
                        .orElseThrow(() -> new BusinessException(
                                "IMAGES_REQUIRED", "At least one image is required"));

        List<String> imageUrls = images.stream()
                .filter(file -> {
                    boolean isImage = Objects.requireNonNull(file.getContentType()).startsWith("image/");
                    boolean isLessThan5MB = file.getSize() < 5252880;
                    return !file.isEmpty() && isImage && isLessThan5MB;
                })
                .map(file -> {
                    try {
                        return cloudinaryService.uploadImage(file);
                    } catch (IOException exception) {
                        log.error("IMAGE UPLOAD FAILED: {}", exception.getMessage());
                        throw new BusinessException("UPLOAD_FAILED", "Failed to upload image");
                    }
                }).toList();

        if (imageUrls.isEmpty()) {
            throw new BusinessException("INVALID_IMAGE", "Upload valid images");
        }

        ServiceDocument updatedService = ServiceMapper.toServiceDaoToDoc(service);
        updatedService.setImages(imageUrls);

        ServiceDocument serviceDocument = serviceRepo.save(updatedService);
        long start = System.currentTimeMillis();
        serviceElasticRepo.save(ServiceMapper.toServiceDocToIndex(serviceDocument));
        ServiceDTO newService = ServiceDTO.toServiceDocToDto(serviceDocument);

        ApiResponse<ServiceDTO> response = ApiResponse.<ServiceDTO>builder()
                .success(Boolean.TRUE)
                .message("Service created successfully")
                .data(newService)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
