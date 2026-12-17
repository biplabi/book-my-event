package com.bookmyevent.booking_service.responseDto;

import com.bookmyevent.booking_service.enums.BookingStatus;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CheckoutResponseDto {
    private Long bookingId;
    private BookingStatus status;
    private String orderId;
    private long amount;
    private String currency;
    private String keyId;
}
