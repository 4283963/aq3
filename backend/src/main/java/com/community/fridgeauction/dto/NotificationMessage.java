package com.community.fridgeauction.dto;

import com.community.fridgeauction.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationMessage {
    private Long id;
    private Long userId;
    private NotificationType type;
    private String title;
    private String content;
    private Long itemId;
    private Long reservationId;
    private LocalDateTime createTime;
}
