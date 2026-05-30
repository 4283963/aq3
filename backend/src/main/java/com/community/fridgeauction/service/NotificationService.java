package com.community.fridgeauction.service;

import com.community.fridgeauction.dto.NotificationMessage;
import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.PriceReservation;
import com.community.fridgeauction.entity.SystemNotification;
import com.community.fridgeauction.enums.NotificationType;
import com.community.fridgeauction.repository.AuctionItemRepository;
import com.community.fridgeauction.repository.SystemNotificationRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    
    private final SystemNotificationRepository notificationRepository;
    private final AuctionItemRepository itemRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    
    @Transactional
    public SystemNotification createPriceReachedNotification(PriceReservation reservation) {
        AuctionItem item = itemRepository.findById(reservation.getItemId()).orElse(null);
        String itemName = item != null ? item.getName() : "商品";
        
        String title = "🎉 捡漏成功！价格已达到您的期望";
        String content = String.format("【%s】已降至 ¥%.2f，达到您设定的期望价格 ¥%.2f，速来抢购！", 
                itemName, reservation.getTargetPrice(), reservation.getTargetPrice());
        
        SystemNotification notification = new SystemNotification();
        notification.setUserId(reservation.getUserId());
        notification.setType(NotificationType.PRICE_REACHED);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setItemId(reservation.getItemId());
        notification.setReservationId(reservation.getId());
        notification.setIsRead(false);
        
        notification = notificationRepository.save(notification);
        
        pushNotification(notification);
        
        log.info("创建价格达标通知: userId={}, itemId={}, targetPrice={}", 
                reservation.getUserId(), reservation.getItemId(), reservation.getTargetPrice());
        
        return notification;
    }
    
    @Transactional
    public void pushNotification(SystemNotification notification) {
        try {
            NotificationMessage message = NotificationMessage.builder()
                    .id(notification.getId())
                    .userId(notification.getUserId())
                    .type(notification.getType())
                    .title(notification.getTitle())
                    .content(notification.getContent())
                    .itemId(notification.getItemId())
                    .reservationId(notification.getReservationId())
                    .createTime(notification.getCreateTime())
                    .build();
            
            String json = objectMapper.writeValueAsString(message);
            messagingTemplate.convertAndSend("/topic/notification/" + notification.getUserId(), json);
            
            log.info("推送通知成功: userId={}, notificationId={}", notification.getUserId(), notification.getId());
        } catch (JsonProcessingException e) {
            log.error("序列化通知消息失败", e);
        }
    }
    
    @Transactional(readOnly = true)
    public List<SystemNotification> getUserNotifications(Long userId, Boolean unreadOnly) {
        if (Boolean.TRUE.equals(unreadOnly)) {
            return notificationRepository.findByUserIdAndIsReadOrderByCreateTimeDesc(userId, false);
        }
        return notificationRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }
    
    @Transactional(readOnly = true)
    public int getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }
    
    @Transactional
    public boolean markAsRead(Long notificationId, Long userId) {
        int updated = notificationRepository.markAsRead(notificationId, userId, LocalDateTime.now());
        return updated > 0;
    }
    
    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsRead(userId, LocalDateTime.now());
    }
    
    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void expireOldReservations() {
        int expired = notificationRepository.markAllAsRead(0L, LocalDateTime.now().minusDays(7));
        if (expired > 0) {
            log.info("自动标记7天前的通知为已读: {}", expired);
        }
    }
}
