package com.bookmyevent.payment_service.service;

import com.bookmyevent.payment_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.payment_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.payment_service.responseDto.OrderResponseDto;
import com.bookmyevent.payment_service.responseDto.PaymentResponseDto;

public interface PaymentService {

    OrderResponseDto createRazorpayOrder(CreateOrderRequestDto requestDto);
    PaymentResponseDto verifyPayment(VerifyPaymentRequestDto requestDto);
}
