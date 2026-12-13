package com.ecommerce.auctionplatform.modules.notification.presentation.rest;

import com.ecommerce.auctionplatform.modules.notification.application.port.in.NotificationUseCase;
import com.ecommerce.auctionplatform.modules.notification.presentation.dto.response.NotificationResponse;
import com.ecommerce.auctionplatform.modules.notification.presentation.mapper.NotificationResponseMapper;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/notifications")
public class NotificationController {

    NotificationUseCase notificationService;
    NotificationResponseMapper responseMapper;

    @GetMapping("/my")
    public List<NotificationResponse> getMyNotifications() {
        return responseMapper.toResponses(notificationService.getMyNotifications());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@PathVariable UUID id) {
        notificationService.markAsRead(id);
    }
}
