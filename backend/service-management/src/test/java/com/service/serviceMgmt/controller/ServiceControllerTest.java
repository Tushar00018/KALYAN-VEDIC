package com.service.serviceMgmt.controller;

import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.response.PagedResponse;
import com.common.common_module.utility.Constants;
import com.service.serviceMgmt.dto.ServiceDTO;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.exceptions.GlobalExceptionHandler;
import com.service.serviceMgmt.filter.RequestIdentityResolver;
import com.service.serviceMgmt.service.ServiceApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ServiceController.class, properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import(GlobalExceptionHandler.class)
class ServiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ServiceApplicationService serviceApplicationService;

    @MockitoBean
    private RequestIdentityResolver identityResolver;

    @Test
    void discoverServicesShouldReturnPagedResponse() throws Exception {
        ServiceDTO dto = new ServiceDTO();
        dto.setId("hall-1");
        dto.setServiceName("Kalyan Mandapam");
        dto.setServiceType(ServiceType.LARGE_HALL);
        dto.setStatus(Status.ACTIVE);

        PagedResponse<ServiceDTO> paged = PagedResponse.<ServiceDTO>builder()
                .content(List.of(dto))
                .page(0)
                .size(12)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .build();

        when(serviceApplicationService.discoverServices(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()
        )).thenReturn(paged);

        mockMvc.perform(get("/service/discover").param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].serviceName").value("Kalyan Mandapam"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void recentViewedByUserIdShouldReturn403ForDifferentUser() throws Exception {
        when(identityResolver.requireAuthenticated(any()))
                .thenReturn(new RequestIdentityResolver.Identity("u-1", "u1@example.com", "USER"));

        mockMvc.perform(get("/service/recent-viewed/u-other")
                        .header(Constants.HEADER_USER_ID, "u-1")
                        .header(Constants.HEADER_USER_ROLE, "USER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void loadElasticDataShouldRejectNonAdmin() throws Exception {
        when(identityResolver.requireAdmin(any())).thenThrow(new ForbiddenException("Admin privileges required"));

        mockMvc.perform(get("/service/loadElasticData")
                        .header(Constants.HEADER_USER_ID, "u-1")
                        .header(Constants.HEADER_USER_ROLE, "USER"))
                .andExpect(status().isForbidden());
    }
}
