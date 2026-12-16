package com.bookmyevent.booking_service.feign;

import com.bookmyevent.booking_service.requestDto.SeatReservationDto;
import com.bookmyevent.booking_service.responseDto.ApiResponse;
import com.bookmyevent.booking_service.responseDto.EventResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "event-service", url = "${event.service.url}")
public interface EventServiceClient {

    /** The user-facing lookup: drafts come back as 404, so they can't be booked. */
    @GetMapping("/events/{id}")
    ApiResponse<EventResponseDto> getEventById(@PathVariable Long id);

    @PostMapping("/admin/events/{eventId}/decreaseSeats")
    void decreaseBookedSeats(@PathVariable Long eventId, @RequestBody List<SeatReservationDto> tickets);

    @PostMapping("/admin/events/{eventId}/increaseSeats")
    void increaseBookedSeats(@PathVariable Long eventId, @RequestBody List<SeatReservationDto> tickets);
}
