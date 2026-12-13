package com.ecommerce.auctionplatform.modules.notification.presentation.rest;

import com.ecommerce.auctionplatform.modules.notification.application.dto.command.AdminSendNotificationCommand;
import com.ecommerce.auctionplatform.modules.notification.application.port.in.AdminNotificationUseCase;
import com.ecommerce.auctionplatform.modules.notification.presentation.dto.request.AdminSendNotificationRequest;
import com.ecommerce.auctionplatform.modules.notification.presentation.dto.response.NotificationResponse;
import com.ecommerce.auctionplatform.modules.notification.presentation.mapper.NotificationResponseMapper;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {
    private final AdminNotificationUseCase adminNotificationUseCase;
    private final NotificationResponseMapper responseMapper;

    @GetMapping
    public PaginatedResult<NotificationResponse> getAllNotifications(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean isRead
    ) {
        return adminNotificationUseCase
                .getAllNotifications(type, isRead, new PaginationRequest(page, limit, "createdAt", false))
                .map(responseMapper::toResponse);
    }

    @GetMapping("/my")
    public List<NotificationResponse> getAdminNotifications() {
        return responseMapper.toResponses(adminNotificationUseCase.getAdminNotifications());
    }

    @GetMapping("/unread-count")
    public Long getUnreadCount() {
        return adminNotificationUseCase.getUnreadCount();
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendNotification(@RequestBody @Valid AdminSendNotificationRequest request) {
        adminNotificationUseCase.sendNotification(new AdminSendNotificationCommand(
                request.userId(), request.roleName(), request.title(), request.content(), request.type()));
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@PathVariable UUID id) {
        adminNotificationUseCase.markAsRead(id);
    }

    @PutMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllAsRead() {
        adminNotificationUseCase.markAllAsRead();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotification(@PathVariable UUID id) {
        adminNotificationUseCase.deleteNotification(id);
    }
}
