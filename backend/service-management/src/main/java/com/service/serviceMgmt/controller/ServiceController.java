package com.service.serviceMgmt.controller;

import com.common.common_module.response.ApiResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.repository.ServiceRepo;
import com.service.serviceMgmt.service.ServiceApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/service")
@RequiredArgsConstructor
public class ServiceController {

    private final ServiceApplicationService serviceApplicationService;
    private final ServiceRepo serviceRepo;

    @GetMapping
    public ResponseEntity<ApiResponse<Iterable<ServiceIndex>>> getIndexedServices() {
        return serviceApplicationService.getServices();
    }

    @GetMapping("/{search}")
    public ResponseEntity<ApiResponse<List<String>>> searchService(@PathVariable String search) {
        return serviceApplicationService.getServicesBySearchText(search);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceDTO>> addService(
            @Valid @RequestBody ServiceDAO service) throws IOException
    {
        return serviceApplicationService.createService(service);
    }

    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ServiceResource>> uploadImages(
            @ModelAttribute List<MultipartFile> files)
    {
        return serviceApplicationService.uploadImages(files);
    }

}
