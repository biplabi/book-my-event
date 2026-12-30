package com.bookmyevent.booking_service.service;

import com.bookmyevent.booking_service.requestDto.BookingRequestDto;
import com.bookmyevent.booking_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.booking_service.responseDto.BookingResponseDto;
import com.bookmyevent.booking_service.responseDto.CheckoutResponseDto;

import java.util.List;

public interface BookingService {
    CheckoutResponseDto bookEvent(BookingRequestDto requestDto, Long userId);
    BookingResponseDto confirmBooking(VerifyPaymentRequestDto requestDto, Long userId);
    /** Every booking, newest first. Admin only. */
    List<BookingResponseDto> getAllBookings();
}
