package com.bookmyevent.event_service.requestDto;

import com.bookmyevent.event_service.entity.TicketType;
import com.bookmyevent.event_service.enums.TicketTypeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SeatReservationDto {
    @NotNull
    private TicketTypeEnum type;
    @Min(1)
    private int quantity;
}
