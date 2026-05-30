package com.community.fridgeauction.entity;

import com.community.fridgeauction.enums.AuctionItemStatus;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "auction_item")
public class AuctionItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 100)
    private String name;
    
    @Column(length = 500)
    private String description;
    
    @Column(name = "image_url", length = 255)
    private String imageUrl;
    
    @Column(name = "original_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal originalPrice;
    
    @Column(name = "current_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal currentPrice;
    
    @Column(name = "min_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal minPrice = new BigDecimal("0.01");
    
    @Column(nullable = false)
    private Integer stock = 1;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuctionItemStatus status = AuctionItemStatus.ACTIVE;
    
    @Column(name = "expire_time", nullable = false)
    private LocalDateTime expireTime;
    
    @Version
    @Column(nullable = false)
    private Integer version = 0;
    
    @CreationTimestamp
    @Column(name = "create_time", nullable = false, updatable = false)
    private LocalDateTime createTime;
    
    @UpdateTimestamp
    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;
}
