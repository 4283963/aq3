package com.community.fridgeauction.service;

import com.community.fridgeauction.dto.LockRequest;
import com.community.fridgeauction.dto.LockResponse;
import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.AuctionOrder;
import com.community.fridgeauction.enums.AuctionItemStatus;
import com.community.fridgeauction.enums.OrderStatus;
import com.community.fridgeauction.repository.AuctionItemRepository;
import com.community.fridgeauction.repository.AuctionOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderLockService {
    
    private final AuctionItemRepository auctionItemRepository;
    private final AuctionOrderRepository auctionOrderRepository;
    private final TaskScheduler taskScheduler;
    private final Random random = new Random();
    
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public LockResponse lockItem(LockRequest request) {
        AuctionItem item = auctionItemRepository.findByIdForUpdate(request.getItemId()).orElse(null);
        if (item == null) {
            return LockResponse.fail("商品不存在");
        }
        
        if (item.getStatus() != AuctionItemStatus.ACTIVE) {
            return LockResponse.fail("商品已被锁定或已过期");
        }
        
        if (item.getStock() <= 0) {
            return LockResponse.fail("商品库存不足");
        }
        
        int newStock = item.getStock() - 1;
        AuctionItemStatus newStatus = newStock > 0 ? AuctionItemStatus.ACTIVE : AuctionItemStatus.LOCKED;
        
        int updated = auctionItemRepository.lockItem(
                item.getId(),
                item.getVersion(),
                newStatus,
                newStock
        );
        
        if (updated == 0) {
            return LockResponse.fail("手慢了，商品已被他人锁定");
        }
        
        AuctionOrder order = new AuctionOrder();
        order.setItemId(item.getId());
        order.setUserId(request.getUserId());
        order.setPrice(item.getCurrentPrice());
        order.setPickupCode(generatePickupCode());
        order.setLockerNumber(generateLockerNumber());
        order.setStatus(OrderStatus.LOCKED);
        order.setPickupExpireTime(LocalDateTime.now().plusMinutes(3));
        
        order = auctionOrderRepository.save(order);
        
        scheduleExpireTask(order.getId(), order.getPickupExpireTime());
        
        log.info("订单创建成功: orderId={}, itemId={}, userId={}", order.getId(), item.getId(), request.getUserId());
        
        return LockResponse.success(
                order.getId(),
                order.getPrice(),
                order.getPickupCode(),
                order.getLockerNumber(),
                order.getPickupExpireTime()
        );
    }
    
    @Transactional
    public boolean confirmPickup(Long orderId, String pickupCode) {
        AuctionOrder order = auctionOrderRepository.findById(orderId).orElse(null);
        if (order == null) {
            return false;
        }
        
        if (!order.getPickupCode().equals(pickupCode)) {
            return false;
        }
        
        if (order.getStatus() != OrderStatus.LOCKED) {
            return false;
        }
        
        if (order.getPickupExpireTime().isBefore(LocalDateTime.now())) {
            return false;
        }
        
        order.setStatus(OrderStatus.PICKED_UP);
        order.setPickupTime(LocalDateTime.now());
        auctionOrderRepository.save(order);
        
        AuctionItem item = auctionItemRepository.findById(order.getItemId()).orElse(null);
        if (item != null && item.getStock() <= 0) {
            item.setStatus(AuctionItemStatus.SOLD);
            auctionItemRepository.save(item);
        }
        
        log.info("取货成功: orderId={}", orderId);
        return true;
    }
    
    @Transactional
    public void expireOrder(Long orderId) {
        AuctionOrder order = auctionOrderRepository.findById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.LOCKED) {
            return;
        }
        
        order.setStatus(OrderStatus.EXPIRED);
        auctionOrderRepository.save(order);
        
        AuctionItem item = auctionItemRepository.findById(order.getItemId()).orElse(null);
        if (item != null) {
            item.setStock(item.getStock() + 1);
            if (item.getStatus() == AuctionItemStatus.LOCKED) {
                item.setStatus(AuctionItemStatus.ACTIVE);
            }
            auctionItemRepository.save(item);
        }
        
        log.info("订单过期已取消: orderId={}", orderId);
    }
    
    public void scheduleExpireTask(Long orderId, LocalDateTime expireTime) {
        Date date = Date.from(expireTime.atZone(ZoneId.systemDefault()).toInstant());
        taskScheduler.schedule(() -> expireOrder(orderId), date);
    }
    
    @Transactional
    public void checkAndExpireOrders() {
        List<AuctionOrder> expiredOrders = auctionOrderRepository.findByStatusAndPickupExpireTimeBefore(
                OrderStatus.LOCKED,
                LocalDateTime.now()
        );
        
        for (AuctionOrder order : expiredOrders) {
            expireOrder(order.getId());
        }
    }
    
    private String generatePickupCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
    
    private String generateLockerNumber() {
        int cabinet = random.nextInt(10) + 1;
        int cell = random.nextInt(30) + 1;
        return String.format("%02d-%02d", cabinet, cell);
    }
    
    public List<AuctionOrder> getUserOrders(Long userId, OrderStatus status) {
        if (status == null) {
            return auctionOrderRepository.findByUserId(userId);
        }
        return auctionOrderRepository.findByUserIdAndStatus(userId, status);
    }
}
