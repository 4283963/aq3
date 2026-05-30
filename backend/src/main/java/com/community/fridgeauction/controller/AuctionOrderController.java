package com.community.fridgeauction.controller;

import com.community.fridgeauction.dto.LockRequest;
import com.community.fridgeauction.dto.LockResponse;
import com.community.fridgeauction.entity.AuctionOrder;
import com.community.fridgeauction.enums.OrderStatus;
import com.community.fridgeauction.service.OrderLockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "订单管理", description = "锁单、取货、订单查询等接口")
@RestController
@RequestMapping("/api/auction")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuctionOrderController {
    
    private final OrderLockService orderLockService;
    
    @Operation(summary = "一键锁单")
    @PostMapping("/lock")
    public LockResponse lockItem(@Valid @RequestBody LockRequest request) {
        return orderLockService.lockItem(request);
    }
    
    @Operation(summary = "确认取货")
    @PostMapping("/orders/{id}/pickup")
    public boolean confirmPickup(
            @PathVariable Long id,
            @RequestParam String pickupCode) {
        return orderLockService.confirmPickup(id, pickupCode);
    }
    
    @Operation(summary = "获取用户订单列表")
    @GetMapping("/orders")
    public List<AuctionOrder> getUserOrders(
            @RequestParam Long userId,
            @RequestParam(required = false) OrderStatus status) {
        return orderLockService.getUserOrders(userId, status);
    }
}
