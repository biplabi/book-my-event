package com.bookmyevent.booking_service.controller;

import com.bookmyevent.booking_service.requestDto.BookingRequestDto;
import com.bookmyevent.booking_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.booking_service.responseDto.ApiResponse;
import com.bookmyevent.booking_service.responseDto.BookingResponseDto;
import com.bookmyevent.booking_service.responseDto.CheckoutResponseDto;
import com.bookmyevent.booking_service.security.JwtUtil;
import com.bookmyevent.booking_service.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.bookmyevent.booking_service.enums.BookingStatus.SEAT_CONFLICT;

@RestController
@RequestMapping("/bookings")
public class BookingController {
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private BookingService bookingService;

    @PostMapping
    public ResponseEntity<ApiResponse<CheckoutResponseDto>> bookEvent(
            @RequestBody @Valid BookingRequestDto requestDto,
            @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        Long userId = jwtUtil.extractUserId(token);

        CheckoutResponseDto responseDto = bookingService.bookEvent(requestDto, userId);

        return switch (responseDto.getStatus()) {
            case PAYMENT_SUCCESS -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ApiResponse<>(true, "Event booked successfully!", responseDto));
            case SEAT_CONFLICT -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiResponse<>(false, "Seats are no longer available.", responseDto));
            case PAYMENT_FAILED -> ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED)
                    .body(new ApiResponse<>(false, "Payment failed. Please try again.", responseDto));
            default -> ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(new ApiResponse<>(true, "Payment is being processed.", responseDto));
        };
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<BookingResponseDto>> confirmBooking(
            @RequestBody @Valid VerifyPaymentRequestDto requestDto,
            @RequestHeader("Authorization") String authHeader) {
        Long userId = jwtUtil.extractUserId(authHeader.substring(7));

        BookingResponseDto responseDto = bookingService.confirmBooking(requestDto, userId);

        return switch (responseDto.getStatus()) {
            case PAYMENT_SUCCESS -> ResponseEntity.ok(
                    new ApiResponse<>(true, "Event booked successfully!", responseDto));
            case PAYMENT_FAILED -> ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED)
                    .body(new ApiResponse<>(false, "Payment failed. Please try again.", responseDto));
            default -> ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(new ApiResponse<>(true, "Payment is being processed.", responseDto));
        };
    }
}
