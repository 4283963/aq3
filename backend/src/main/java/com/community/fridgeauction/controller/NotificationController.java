package com.community.fridgeauction.controller;

import com.community.fridgeauction.entity.SystemNotification;
import com.community.fridgeauction.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "系统通知", description = "系统通知管理接口")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    
    private final NotificationService notificationService;
    
    @Operation(summary = "获取用户通知列表")
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserNotifications(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "false") Boolean unreadOnly) {
        List<SystemNotification> notifications = notificationService.getUserNotifications(userId, unreadOnly);
        int unreadCount = notificationService.getUnreadCount(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", notifications);
        result.put("unreadCount", unreadCount);
        return ResponseEntity.ok(result);
    }
    
    @Operation(summary = "获取未读消息数量")
    @GetMapping("/user/{userId}/unread-count")
    public ResponseEntity<Map<String, Object>> getUnreadCount(@PathVariable Long userId) {
        int count = notificationService.getUnreadCount(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("count", count);
        return ResponseEntity.ok(result);
    }
    
    @Operation(summary = "标记通知为已读")
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<Map<String, Object>> markAsRead(
            @PathVariable Long notificationId,
            @RequestParam Long userId) {
        boolean updated = notificationService.markAsRead(notificationId, userId);
        Map<String, Object> result = new HashMap<>();
        if (updated) {
            result.put("success", true);
            result.put("message", "标记成功");
            return ResponseEntity.ok(result);
        } else {
            result.put("success", false);
            result.put("message", "标记失败");
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @Operation(summary = "标记所有通知为已读")
    @PutMapping("/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead(@RequestParam Long userId) {
        int count = notificationService.markAllAsRead(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "已标记 " + count + " 条通知为已读");
        return ResponseEntity.ok(result);
    }
}
