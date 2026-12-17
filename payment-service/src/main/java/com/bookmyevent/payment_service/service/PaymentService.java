package com.bookmyevent.payment_service.service;

import com.bookmyevent.payment_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.payment_service.responseDto.OrderResponseDto;
import com.bookmyevent.payment_service.responseDto.PaymentResponseDto;

public interface PaymentService {
    PaymentResponseDto initiatePayment(CreateOrderRequestDto requestDto);

    OrderResponseDto createRazorpayOrder(CreateOrderRequestDto requestDto);
}
