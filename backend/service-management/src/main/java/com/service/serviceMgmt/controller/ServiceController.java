package com.service.serviceMgmt.controller;

import com.common.common_module.response.ApiResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.indices.AuditIndex;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.model.Audit;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.repository.ServiceRepo;
import com.service.serviceMgmt.service.ServiceApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/service")
@RequiredArgsConstructor
public class ServiceController {

    private final ServiceApplicationService serviceApplicationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> getIndexedServices() {
        ApiResponse<List<ServiceDTO>> response = ApiResponse.<List<ServiceDTO>>builder()
                .success(Boolean.TRUE)
                .message("Fetched all services successfully")
                .data(serviceApplicationService.getServices())
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceDTO>> addService(
            @Valid @RequestBody ServiceDAO service) throws IOException
    {
        return serviceApplicationService.createService(service);
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<String>>> searchService(@RequestParam String search) {
        return serviceApplicationService.getServicesBySearchText(search);
    }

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

    @PostMapping(path = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ServiceResource>> uploadImages(
            @ModelAttribute List<MultipartFile> files)
    {
        return serviceApplicationService.uploadImages(files);
    }

    @GetMapping("/loadElasticData")
    public ResponseEntity<Void> loadElasticData () {
        serviceApplicationService.loadElasticData();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/audit")
    public ResponseEntity<ApiResponse<Audit>> insertAudit(@RequestBody Audit audit) {
        return serviceApplicationService.insertAuditLogs(audit);
    }

    @GetMapping("/recent-viewed/{userId}")
    public ResponseEntity<ApiResponse<List<ServiceDTO>>> getAuditData(@PathVariable String userId) {
        ApiResponse<List<ServiceDTO>> response = ApiResponse.<List<ServiceDTO>>builder()
                .success(true)
                .message("Recently viewed Services")
                .data(serviceApplicationService.getAllAudits(userId))
                .build();
        return ResponseEntity.ok(response);
    }

}
