package com.bookmyevent.payment_service.controller;

import com.bookmyevent.payment_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.payment_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.payment_service.responseDto.ApiResponse;
import com.bookmyevent.payment_service.responseDto.OrderResponseDto;
import com.bookmyevent.payment_service.responseDto.PaymentResponseDto;
import com.bookmyevent.payment_service.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<ApiResponse<OrderResponseDto>> createRazorpayOrder(@RequestBody @Valid CreateOrderRequestDto requestDto) {
        OrderResponseDto responseDto = paymentService.createRazorpayOrder(requestDto);

        return ResponseEntity.ok(new ApiResponse<>(true, "Order created successfully!", responseDto));
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<PaymentResponseDto>> verifyPayment(@RequestBody @Valid VerifyPaymentRequestDto requestDto) {
        PaymentResponseDto responseDto = paymentService.verifyPayment(requestDto);
        boolean ok = "SUCCESS".equals(responseDto.getPaymentStatus());
        return ResponseEntity.ok(new ApiResponse<>(true, "Payment validated", responseDto));
    }
}
