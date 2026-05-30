package com.community.fridgeauction.repository;

import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.enums.AuctionItemStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuctionItemRepository extends JpaRepository<AuctionItem, Long> {
    List<AuctionItem> findByStatus(AuctionItemStatus status);
    
    List<AuctionItem> findByStatusAndExpireTimeAfter(AuctionItemStatus status, LocalDateTime time);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
        @QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")
    })
    @Query("SELECT i FROM AuctionItem i WHERE i.id = :id")
    Optional<AuctionItem> findByIdForUpdate(@Param("id") Long id);
    
    @Modifying
    @Query("UPDATE AuctionItem i SET i.status = :status, i.stock = :stock, i.version = i.version + 1 WHERE i.id = :id AND i.version = :version")
    int lockItem(@Param("id") Long id, @Param("version") Integer version, 
                 @Param("status") AuctionItemStatus status, @Param("stock") Integer stock);
    
    @Modifying
    @Query("UPDATE AuctionItem i SET i.status = 'EXPIRED' WHERE i.status = 'ACTIVE' AND i.expireTime < :now")
    int expireItems(@Param("now") LocalDateTime now);
}
