package com.bookmyevent.payment_service.responseDto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OrderResponseDto {
    private String orderId;
    private long amount;
    private String currency;
    private String keyId;
}
