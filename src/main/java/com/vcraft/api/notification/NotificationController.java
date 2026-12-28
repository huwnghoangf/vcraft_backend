package com.vcraft.api.notification;

import com.vcraft.api.CallerResolver;
import com.vcraft.api.dto.PageResponse;
import com.vcraft.domain.model.Caller;
import com.vcraft.domain.model.Notification;
import com.vcraft.domain.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "10. Notifications", description = "Thông báo tương tác giữa Người mua, Xưởng gốm và Ban quản lý")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Danh sách thông báo của người dùng hiện tại")
    public ResponseEntity<PageResponse<Notification>> getMyNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        Caller caller = CallerResolver.resolve(authentication);
        List<Notification> data = notificationService.getMyNotifications(caller, page, limit);
        long total = notificationService.countMyNotifications(caller);
        return ResponseEntity.ok(PageResponse.of(data, page, limit, total));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Số lượng thông báo chưa đọc")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        Caller caller = CallerResolver.resolve(authentication);
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.countUnread(caller)));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Đánh dấu một thông báo đã đọc")
    public ResponseEntity<Notification> markAsRead(Authentication authentication,
                                                   @PathVariable UUID id) {
        Caller caller = CallerResolver.resolve(authentication);
        return ResponseEntity.ok(notificationService.markAsRead(caller, id));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Đánh dấu tất cả thông báo đã đọc")
    public ResponseEntity<Map<String, String>> markAllAsRead(Authentication authentication) {
        Caller caller = CallerResolver.resolve(authentication);
        notificationService.markAllAsRead(caller);
        return ResponseEntity.ok(Map.of("message", "Đã đánh dấu tất cả thông báo là đã đọc"));
    }
}
