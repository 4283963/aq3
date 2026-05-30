package com.community.fridgeauction.entity;

import com.community.fridgeauction.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "auction_order", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_item_id", columnList = "item_id"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_pickup_expire_time", columnList = "pickup_expire_time")
})
public class AuctionOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "item_id", nullable = false)
    private Long itemId;
    
    @Column(name = "user_id", nullable = false)
    private Long userId;
    
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
    
    @Column(name = "pickup_code", nullable = false, length = 50, unique = true)
    private String pickupCode;
    
    @Column(name = "locker_number", nullable = false, length = 20)
    private String lockerNumber;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.LOCKED;
    
    @CreationTimestamp
    @Column(name = "lock_time", nullable = false, updatable = false)
    private LocalDateTime lockTime;
    
    @Column(name = "pickup_expire_time", nullable = false)
    private LocalDateTime pickupExpireTime;
    
    @Column(name = "pickup_time")
    private LocalDateTime pickupTime;
}
