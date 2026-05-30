package com.community.fridgeauction.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LockRequest {
    @NotNull(message = "商品ID不能为空")
    private Long itemId;
    
    @NotNull(message = "用户ID不能为空")
    private Long userId;
}
