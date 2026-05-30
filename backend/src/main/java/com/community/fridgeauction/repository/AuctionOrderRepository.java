package com.community.fridgeauction.repository;

import com.community.fridgeauction.entity.AuctionOrder;
import com.community.fridgeauction.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuctionOrderRepository extends JpaRepository<AuctionOrder, Long> {
    List<AuctionOrder> findByUserId(Long userId);
    
    List<AuctionOrder> findByUserIdAndStatus(Long userId, OrderStatus status);
    
    Optional<AuctionOrder> findByPickupCode(String pickupCode);
    
    List<AuctionOrder> findByStatusAndPickupExpireTimeBefore(OrderStatus status, LocalDateTime time);
    
    @Modifying
    @Query("UPDATE AuctionOrder o SET o.status = 'EXPIRED' WHERE o.id = :id")
    int expireOrder(@Param("id") Long id);
}
