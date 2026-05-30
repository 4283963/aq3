package com.community.fridgeauction.service;

import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.PriceHistory;
import com.community.fridgeauction.enums.AuctionItemStatus;
import com.community.fridgeauction.repository.AuctionItemRepository;
import com.community.fridgeauction.repository.PriceHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuctionItemService {
    
    private final AuctionItemRepository auctionItemRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    
    public Page<AuctionItem> getItems(int page, int size, AuctionItemStatus status) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createTime"));
        if (status != null) {
            return auctionItemRepository.findAll((root, query, cb) -> 
                cb.equal(root.get("status"), status), pageRequest);
        }
        return auctionItemRepository.findAll(pageRequest);
    }
    
    public List<AuctionItem> getActiveItems() {
        return auctionItemRepository.findByStatus(AuctionItemStatus.ACTIVE);
    }
    
    public AuctionItem getItemById(Long id) {
        return auctionItemRepository.findById(id).orElse(null);
    }
    
    public List<PriceHistory> getPriceHistory(Long itemId) {
        return priceHistoryRepository.findByItemIdOrderByTimestampAsc(itemId);
    }
}
