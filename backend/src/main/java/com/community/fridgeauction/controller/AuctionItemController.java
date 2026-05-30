package com.community.fridgeauction.controller;

import com.community.fridgeauction.entity.AuctionItem;
import com.community.fridgeauction.entity.PriceHistory;
import com.community.fridgeauction.enums.AuctionItemStatus;
import com.community.fridgeauction.service.AuctionItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "拍卖商品管理", description = "商品列表、详情、价格历史等接口")
@RestController
@RequestMapping("/api/auction")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuctionItemController {
    
    private final AuctionItemService auctionItemService;
    
    @Operation(summary = "获取拍卖商品列表")
    @GetMapping("/items")
    public Page<AuctionItem> getItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) AuctionItemStatus status) {
        return auctionItemService.getItems(page, size, status);
    }
    
    @Operation(summary = "获取所有活跃商品")
    @GetMapping("/items/active")
    public List<AuctionItem> getActiveItems() {
        return auctionItemService.getActiveItems();
    }
    
    @Operation(summary = "获取商品详情")
    @GetMapping("/items/{id}")
    public AuctionItem getItemById(@PathVariable Long id) {
        return auctionItemService.getItemById(id);
    }
    
    @Operation(summary = "获取商品价格历史")
    @GetMapping("/items/{id}/price-history")
    public List<PriceHistory> getPriceHistory(@PathVariable Long id) {
        return auctionItemService.getPriceHistory(id);
    }
}
