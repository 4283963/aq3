package com.community.fridgeauction.service;

import com.community.fridgeauction.dto.CreateReservationRequest;
import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.PriceReservation;
import com.community.fridgeauction.enums.AuctionItemStatus;
import com.community.fridgeauction.enums.ReservationStatus;
import com.community.fridgeauction.repository.AuctionItemRepository;
import com.community.fridgeauction.repository.PriceReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PriceReservationService {
    
    private final PriceReservationRepository reservationRepository;
    private final AuctionItemRepository itemRepository;
    private final NotificationService notificationService;
    
    @Transactional
    public PriceReservation createReservation(CreateReservationRequest request) {
        AuctionItem item = itemRepository.findById(request.getItemId()).orElse(null);
        if (item == null) {
            throw new IllegalArgumentException("商品不存在");
        }
        
        if (item.getStatus() != AuctionItemStatus.ACTIVE) {
            throw new IllegalArgumentException("商品已锁定或已过期，无法预约");
        }
        
        if (request.getTargetPrice().compareTo(item.getMinPrice()) < 0) {
            throw new IllegalArgumentException("期望价格不能低于商品最低价 ¥" + item.getMinPrice());
        }
        
        if (request.getTargetPrice().compareTo(item.getCurrentPrice()) >= 0) {
            throw new IllegalArgumentException("期望价格必须低于当前价格 ¥" + item.getCurrentPrice());
        }
        
        Optional<PriceReservation> existing = reservationRepository.findByItemIdAndUserId(
                request.getItemId(), request.getUserId());
        
        if (existing.isPresent()) {
            PriceReservation reservation = existing.get();
            if (reservation.getStatus() == ReservationStatus.ACTIVE) {
                reservation.setTargetPrice(request.getTargetPrice());
                reservation.setExpireTime(item.getExpireTime());
                reservation.setNotified(false);
                reservation.setNotifyTime(null);
                log.info("更新价格预约: userId={}, itemId={}, targetPrice={}", 
                        request.getUserId(), request.getItemId(), request.getTargetPrice());
                return reservationRepository.save(reservation);
            } else {
                reservationRepository.delete(reservation);
            }
        }
        
        PriceReservation reservation = new PriceReservation();
        reservation.setItemId(request.getItemId());
        reservation.setUserId(request.getUserId());
        reservation.setTargetPrice(request.getTargetPrice());
        reservation.setStatus(ReservationStatus.ACTIVE);
        reservation.setNotified(false);
        reservation.setExpireTime(item.getExpireTime());
        
        log.info("创建价格预约: userId={}, itemId={}, targetPrice={}", 
                request.getUserId(), request.getItemId(), request.getTargetPrice());
        
        return reservationRepository.save(reservation);
    }
    
    @Transactional(readOnly = true)
    public List<PriceReservation> getUserReservations(Long userId, ReservationStatus status) {
        if (status != null) {
            return reservationRepository.findByUserIdAndStatus(userId, status);
        }
        return reservationRepository.findByUserId(userId);
    }
    
    @Transactional
    public boolean cancelReservation(Long reservationId, Long userId) {
        PriceReservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null || !reservation.getUserId().equals(userId)) {
            return false;
        }
        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            return false;
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservationRepository.save(reservation);
        log.info("取消价格预约: reservationId={}, userId={}", reservationId, userId);
        return true;
    }
    
    @Transactional
    public void checkAndTriggerReservations(Long itemId, BigDecimal currentPrice) {
        LocalDateTime now = LocalDateTime.now();
        
        List<PriceReservation> triggered = reservationRepository.findTriggeredReservations(
                itemId, currentPrice, now);
        
        if (triggered.isEmpty()) {
            return;
        }
        
        log.info("商品 {} 价格降至 ¥{}，触发 {} 个价格预约", itemId, currentPrice, triggered.size());
        
        for (PriceReservation reservation : triggered) {
            try {
                reservationRepository.updateReservationStatus(
                        reservation.getId(),
                        ReservationStatus.TRIGGERED,
                        true,
                        now
                );
                
                notificationService.createPriceReachedNotification(reservation);
                
            } catch (Exception e) {
                log.error("处理价格预约失败: reservationId={}", reservation.getId(), e);
            }
        }
    }
    
    @Scheduled(cron = "0 */10 * * * *")
    @Transactional
    public void expireReservations() {
        int expired = reservationRepository.expireReservations(LocalDateTime.now());
        if (expired > 0) {
            log.info("过期预约清理: {} 个预约已过期", expired);
        }
    }
    
    @Transactional(readOnly = true)
    public Optional<PriceReservation> getUserReservationForItem(Long itemId, Long userId) {
        return reservationRepository.findByItemIdAndUserId(itemId, userId);
    }
}
