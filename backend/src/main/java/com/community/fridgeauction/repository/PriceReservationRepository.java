package com.community.fridgeauction.repository;

import com.community.fridgeauction.entity.PriceReservation;
import com.community.fridgeauction.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceReservationRepository extends JpaRepository<PriceReservation, Long> {
    
    Optional<PriceReservation> findByItemIdAndUserId(Long itemId, Long userId);
    
    List<PriceReservation> findByUserId(Long userId);
    
    List<PriceReservation> findByUserIdAndStatus(Long userId, ReservationStatus status);
    
    @Query("SELECT r FROM PriceReservation r WHERE r.itemId = :itemId AND r.status = 'ACTIVE' " +
           "AND r.targetPrice >= :currentPrice AND r.notified = false AND r.expireTime > :now")
    List<PriceReservation> findTriggeredReservations(
            @Param("itemId") Long itemId,
            @Param("currentPrice") BigDecimal currentPrice,
            @Param("now") LocalDateTime now
    );
    
    @Modifying
    @Query("UPDATE PriceReservation r SET r.status = :status, r.notified = :notified, " +
           "r.notifyTime = :notifyTime WHERE r.id = :id")
    int updateReservationStatus(
            @Param("id") Long id,
            @Param("status") ReservationStatus status,
            @Param("notified") Boolean notified,
            @Param("notifyTime") LocalDateTime notifyTime
    );
    
    @Modifying
    @Query("UPDATE PriceReservation r SET r.status = 'EXPIRED' WHERE r.status = 'ACTIVE' AND r.expireTime < :now")
    int expireReservations(@Param("now") LocalDateTime now);
}
