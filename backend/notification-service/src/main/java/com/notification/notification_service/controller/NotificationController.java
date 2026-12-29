package com.notification.notification_service.controller;

import com.common.common_module.resilience.CircuitBreakerExecutor;
import com.common.common_module.response.ApiResponse;
import com.common.common_module.response.PagedResponse;
import com.notification.notification_service.filter.RequestIdentityResolver;
import com.notification.notification_service.model.Notification;
import com.notification.notification_service.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "In-app notification feed for booking and payment lifecycle updates")
public class NotificationController {

    private final NotificationService notificationService;
    private final RequestIdentityResolver identityResolver;
    private final CircuitBreakerExecutor circuitBreakerExecutor;

    @Operation(summary = "Get paginated notifications for current authenticated user")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Notification>>> getMyNotifications(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return circuitBreakerExecutor.execute(
                "notificationFeed",
                () -> ResponseEntity.ok(ApiResponse.<PagedResponse<Notification>>builder()
                        .success(true)
                        .message("Notifications fetched successfully")
                        .data(notificationService.getUserNotifications(identity.userId(), page, size))
                        .build()),
                ex -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.<PagedResponse<Notification>>builder()
                        .success(false)
                        .message("Notification service is temporarily unavailable. Please try again shortly.")
                        .data(PagedResponse.<Notification>builder()
                                .content(List.of())
                                .page(page)
                                .size(size)
                                .totalElements(0)
                                .totalPages(0)
                                .last(true)
                                .build())
                        .build())
        );
    }

    @Operation(summary = "Get unread notification count for current authenticated user")
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(HttpServletRequest request) {
        var identity = identityResolver.requireAuthenticated(request);
        long count = notificationService.getUnreadCount(identity.userId());
        return ResponseEntity.ok(ApiResponse.<Map<String, Long>>builder()
                .success(true)
                .message("Unread notification count")
                .data(Map.of("unreadCount", count))
                .build());
    }

    @Operation(summary = "Mark a notification as read")
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Notification>> markAsRead(
            HttpServletRequest request,
            @PathVariable String notificationId
    ) {
        var identity = identityResolver.requireAuthenticated(request);
        return ResponseEntity.ok(ApiResponse.<Notification>builder()
                .success(true)
                .message("Notification marked as read")
                .data(notificationService.markAsRead(notificationId, identity.userId()))
                .build());
    }

    @Operation(summary = "Mark all notifications as read for current user")
    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(HttpServletRequest request) {
        var identity = identityResolver.requireAuthenticated(request);
        int updated = notificationService.markAllAsRead(identity.userId());
        return ResponseEntity.ok(ApiResponse.<Map<String, Integer>>builder()
                .success(true)
                .message("All notifications marked as read")
                .data(Map.of("updatedCount", updated))
                .build());
    }
}
