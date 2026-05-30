package com.community.fridgeauction.service;

import com.community.fridgeauction.dto.PriceUpdateMessage;
import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.PriceHistory;
import com.community.fridgeauction.enums.AuctionItemStatus;
import com.community.fridgeauction.repository.AuctionItemRepository;
import com.community.fridgeauction.repository.PriceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PriceCalculationService {
    
    private final AuctionItemRepository auctionItemRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final PriceReservationService priceReservationService;
    
    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void calculateAndUpdatePrices() {
        log.info("开始执行定时价格更新任务");
        
        expireOverdueItems();
        
        List<AuctionItem> activeItems = auctionItemRepository.findByStatus(AuctionItemStatus.ACTIVE);
        
        for (AuctionItem item : activeItems) {
            try {
                BigDecimal newPrice = calculatePrice(item);
                
                if (newPrice.compareTo(item.getCurrentPrice()) < 0) {
                    item.setCurrentPrice(newPrice);
                    auctionItemRepository.save(item);
                    
                    PriceHistory history = new PriceHistory();
                    history.setItemId(item.getId());
                    history.setPrice(newPrice);
                    priceHistoryRepository.save(history);
                    
                    pushPriceUpdate(item, newPrice);
                    
                    priceReservationService.checkAndTriggerReservations(item.getId(), newPrice);
                    
                    log.info("商品 {} 价格更新: {} -> {}", item.getName(), item.getCurrentPrice(), newPrice);
                }
            } catch (Exception e) {
                log.error("更新商品价格失败: {}", item.getName(), e);
            }
        }
        
        log.info("定时价格更新任务完成");
    }
    
    public BigDecimal calculatePrice(AuctionItem item) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime createTime = item.getCreateTime();
        LocalDateTime expireTime = item.getExpireTime();
        
        long totalDuration = Duration.between(createTime, expireTime).toMillis();
        long elapsedDuration = Duration.between(createTime, now).toMillis();
        
        double timeRatio = Math.min(1.0, (double) elapsedDuration / totalDuration);
        double remainingRatio = 1.0 - timeRatio;
        double urgencyCoefficient = 1.0 + (1.0 - remainingRatio) * 0.5;
        
        double discountRate = 0.02 * urgencyCoefficient;
        
        BigDecimal newPrice = item.getCurrentPrice()
                .multiply(BigDecimal.valueOf(1 - discountRate))
                .setScale(2, RoundingMode.HALF_UP);
        
        return newPrice.max(item.getMinPrice());
    }
    
    private void pushPriceUpdate(AuctionItem item, BigDecimal newPrice) {
        BigDecimal discount = item.getOriginalPrice()
                .subtract(newPrice)
                .divide(item.getOriginalPrice(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP);
        
        PriceUpdateMessage message = new PriceUpdateMessage(
                item.getId(),
                newPrice,
                item.getOriginalPrice(),
                discount,
                LocalDateTime.now()
        );
        
        messagingTemplate.convertAndSend("/topic/price/" + item.getId(), message);
        messagingTemplate.convertAndSend("/topic/prices", message);
    }
    
    @Transactional
    public void expireOverdueItems() {
        int expired = auctionItemRepository.expireItems(LocalDateTime.now());
        if (expired > 0) {
            log.info("过期商品数量: {}", expired);
        }
    }
}
