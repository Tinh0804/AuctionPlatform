package com.ecommerce.auctionplatform.modules.notification.application.port.in;

import com.ecommerce.auctionplatform.modules.notification.application.dto.command.AdminSendNotificationCommand;
import com.ecommerce.auctionplatform.modules.notification.application.dto.response.NotificationResponse;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;

import java.util.List;
import java.util.UUID;

public interface AdminNotificationUseCase {
    PaginatedResult<NotificationResponse> getAllNotifications(String type, Boolean read, PaginationRequest pagination);

    List<NotificationResponse> getAdminNotifications();

    long getUnreadCount();

    void sendNotification(AdminSendNotificationCommand command);

    void markAsRead(UUID notificationId);

    void markAllAsRead();

    void deleteNotification(UUID notificationId);
}
