package com.community.fridgeauction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateReservationRequest {
    
    @NotNull(message = "商品ID不能为空")
    private Long itemId;
    
    @NotNull(message = "用户ID不能为空")
    private Long userId;
    
    @NotNull(message = "期望价格不能为空")
    @DecimalMin(value = "0.01", message = "期望价格不能小于0.01元")
    private BigDecimal targetPrice;
}
