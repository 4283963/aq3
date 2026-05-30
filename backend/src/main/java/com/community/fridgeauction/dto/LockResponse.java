package com.community.fridgeauction.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LockResponse {
    private boolean success;
    private Long orderId;
    private BigDecimal price;
    private String pickupCode;
    private String lockerNumber;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expireTime;
    
    private String message;
    
    public static LockResponse success(Long orderId, BigDecimal price, String pickupCode, String lockerNumber, LocalDateTime expireTime) {
        return new LockResponse(true, orderId, price, pickupCode, lockerNumber, expireTime, null);
    }
    
    public static LockResponse fail(String message) {
        return new LockResponse(false, null, null, null, null, null, message);
    }
}
