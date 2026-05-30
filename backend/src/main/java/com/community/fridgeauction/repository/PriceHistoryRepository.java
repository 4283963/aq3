package com.community.fridgeauction.repository;

import com.community.fridgeauction.entity.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    List<PriceHistory> findByItemIdOrderByTimestampAsc(Long itemId);
    List<PriceHistory> findByItemIdOrderByTimestampDesc(Long itemId);
}
