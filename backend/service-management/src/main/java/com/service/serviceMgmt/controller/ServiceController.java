package com.service.serviceMgmt.controller;

import com.common.common_module.response.ApiResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.indices.AuditIndex;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.model.Audit;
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
    public ResponseEntity<ApiResponse<List<ServiceIndex>>> searchServiceByName(@PathVariable String serviceName) {
        return serviceApplicationService.searchServiceByName(serviceName);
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

    @GetMapping("/recent-viewed")
    public ResponseEntity<ApiResponse<List<ServiceIndex>>> getAuditData() {
        return serviceApplicationService.getAllAudits();
    }

}
