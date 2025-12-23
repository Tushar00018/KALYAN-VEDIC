package com.service.serviceMgmt.controller;

import com.common.common_module.response.ApiResponse;
import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.service.ServiceApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/service")
@RequiredArgsConstructor
public class ServiceController {

    private final ServiceApplicationService serviceApplicationService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ServiceDTO>> addService(
            @Valid @ModelAttribute ServiceDAO service) throws IOException
    {
        return serviceApplicationService.createService(service);
    }

}
