package com.community.fridgeauction.controller;

import com.community.fridgeauction.dto.CreateReservationRequest;
import com.community.fridgeauction.entity.PriceReservation;
import com.community.fridgeauction.enums.ReservationStatus;
import com.community.fridgeauction.service.PriceReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Tag(name = "价格预约", description = "价格捡漏预约管理接口")
@RestController
@RequestMapping("/api/reservation")
@RequiredArgsConstructor
public class PriceReservationController {
    
    private final PriceReservationService reservationService;
    
    @Operation(summary = "创建价格预约", description = "用户设置期望价格，当价格降到目标时自动通知")
    @PostMapping
    public ResponseEntity<Map<String, Object>> createReservation(
            @Valid @RequestBody CreateReservationRequest request) {
        try {
            PriceReservation reservation = reservationService.createReservation(request);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "预约成功");
            result.put("data", reservation);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }
    
    @Operation(summary = "获取用户预约列表")
    @GetMapping("/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserReservations(
            @PathVariable Long userId,
            @RequestParam(required = false) ReservationStatus status) {
        List<PriceReservation> reservations = reservationService.getUserReservations(userId, status);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", reservations);
        return ResponseEntity.ok(result);
    }
    
    @Operation(summary = "获取用户对某商品的预约")
    @GetMapping("/item/{itemId}/user/{userId}")
    public ResponseEntity<Map<String, Object>> getUserReservationForItem(
            @PathVariable Long itemId,
            @PathVariable Long userId) {
        Optional<PriceReservation> reservation = reservationService.getUserReservationForItem(itemId, userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("data", reservation.orElse(null));
        return ResponseEntity.ok(result);
    }
    
    @Operation(summary = "取消价格预约")
    @DeleteMapping("/{reservationId}")
    public ResponseEntity<Map<String, Object>> cancelReservation(
            @PathVariable Long reservationId,
            @RequestParam Long userId) {
        boolean cancelled = reservationService.cancelReservation(reservationId, userId);
        Map<String, Object> result = new HashMap<>();
        if (cancelled) {
            result.put("success", true);
            result.put("message", "取消成功");
            return ResponseEntity.ok(result);
        } else {
            result.put("success", false);
            result.put("message", "取消失败，预约不存在或已过期");
            return ResponseEntity.badRequest().body(result);
        }
    }
}
