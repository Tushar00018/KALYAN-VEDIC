package com.notification.notification_service.controller;

import com.common.common_module.exception.UnauthorizedException;
import com.common.common_module.utility.Constants;
import com.notification.notification_service.exceptions.GlobalExceptionHandler;
import com.notification.notification_service.filter.RequestIdentityResolver;
import com.notification.notification_service.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = NotificationController.class, properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import(GlobalExceptionHandler.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private RequestIdentityResolver identityResolver;

    @Test
    void unreadCountShouldReturnCountForAuthenticatedUser() throws Exception {
        when(identityResolver.requireAuthenticated(any()))
                .thenReturn(new RequestIdentityResolver.Identity("u-1", "u1@example.com", "USER"));
        when(notificationService.getUnreadCount("u-1")).thenReturn(3L);

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header(Constants.HEADER_USER_ID, "u-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(3));
    }

    @Test
    void notificationsShouldReturn401WhenUnauthenticated() throws Exception {
        when(identityResolver.requireAuthenticated(any()))
                .thenThrow(new UnauthorizedException("Authentication required"));

        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized());
    }
}
