package com.bookmyevent.booking_service.feign;

import com.bookmyevent.booking_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.booking_service.requestDto.PaymentRequestDto;
import com.bookmyevent.booking_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.booking_service.responseDto.ApiResponse;
import com.bookmyevent.booking_service.responseDto.OrderResponseDto;
import com.bookmyevent.booking_service.responseDto.PaymentResponseDto;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "payment-service", url = "${payment.service.url}")
public interface PaymentServiceClient {
    @PostMapping("/payment/initiate")
    ApiResponse<PaymentResponseDto> initiatePayment(PaymentRequestDto requestDto);

    @PostMapping("/payment/create-order")
    ApiResponse<OrderResponseDto> createRazorpayOrder(@RequestBody @Valid CreateOrderRequestDto requestDto);

    @PostMapping("/payment/verify")
    ApiResponse<PaymentResponseDto> verifyPayment(@RequestBody @Valid VerifyPaymentRequestDto requestDto);
}
