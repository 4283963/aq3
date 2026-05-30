package com.community.fridgeauction.repository;

import com.community.fridgeauction.entity.SystemNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SystemNotificationRepository extends JpaRepository<SystemNotification, Long> {
    
    List<SystemNotification> findByUserIdOrderByCreateTimeDesc(Long userId);
    
    List<SystemNotification> findByUserIdAndIsReadOrderByCreateTimeDesc(Long userId, Boolean isRead);
    
    int countByUserIdAndIsRead(Long userId, Boolean isRead);
    
    @Modifying
    @Query("UPDATE SystemNotification n SET n.isRead = true, n.readTime = :readTime WHERE n.id = :id AND n.userId = :userId")
    int markAsRead(@Param("id") Long id, @Param("userId") Long userId, @Param("readTime") LocalDateTime readTime);
    
    @Modifying
    @Query("UPDATE SystemNotification n SET n.isRead = true, n.readTime = :readTime WHERE n.userId = :userId")
    int markAllAsRead(@Param("userId") Long userId, @Param("readTime") LocalDateTime readTime);
}
