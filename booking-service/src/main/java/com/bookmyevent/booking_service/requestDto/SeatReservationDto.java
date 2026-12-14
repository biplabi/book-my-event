package com.bookmyevent.booking_service.requestDto;

import com.bookmyevent.booking_service.enums.TicketTypeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SeatReservationDto {
    @NotNull
    private TicketTypeEnum type;
    @Min(1)
    private int quantity;
}
