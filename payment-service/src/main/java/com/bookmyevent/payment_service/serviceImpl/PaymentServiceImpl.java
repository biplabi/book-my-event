package com.bookmyevent.payment_service.serviceImpl;

import com.bookmyevent.payment_service.Utils.PaymentUtil;
import com.bookmyevent.payment_service.entity.Payment;
import com.bookmyevent.payment_service.enums.PaymentStatus;
import com.bookmyevent.payment_service.exception.ResourceNotFoundException;
import com.bookmyevent.payment_service.repository.PaymentRepository;
import com.bookmyevent.payment_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.payment_service.requestDto.VerifyPaymentRequestDto;
import com.bookmyevent.payment_service.responseDto.OrderResponseDto;
import com.bookmyevent.payment_service.responseDto.PaymentResponseDto;
import com.bookmyevent.payment_service.service.PaymentService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentServiceImpl implements PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;
    @Value("${razorpay.key-id}")
    private String keyId;
    @Value(("${razorpay.key-secret}"))
    private String keySecret;

    @Override
    public OrderResponseDto createRazorpayOrder(CreateOrderRequestDto requestDto) {
        long paisa = requestDto.getBookingAmount()
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
        try {
            //Connectio to razorpay
            RazorpayClient client = new RazorpayClient(keyId, keySecret);

            JSONObject options = new JSONObject();
            options.put("amount", paisa);
            options.put("currency", "INR");
            options.put("receipt", "booking_" + requestDto.getBookingId());

            Order order = client.orders.create(options);
            String orderId = order.get("id");
            Payment payment = Payment.builder()
                    .transactionId(UUID.randomUUID().toString())
                    .bookingId(requestDto.getBookingId())
                    .userId(requestDto.getUserId())
                    .amount(requestDto.getBookingAmount())
                    .paymentStatus(PaymentStatus.PENDING)
                    .razorpayOrderId(orderId)
                    .build();
            paymentRepository.save(payment);

            return new OrderResponseDto(orderId, paisa, "INR", keyId);
        } catch (RazorpayException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public PaymentResponseDto verifyPayment(VerifyPaymentRequestDto requestDto) {
        Payment payment = paymentRepository.findByBookingId(requestDto.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment has not been created with this booking id!"));
        if (!payment.getRazorpayOrderId().equals(requestDto.getRazorpayOrderId())) {
            throw new IllegalArgumentException("Order does not belong to this booking!");
        }
        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            return toResponseDto(payment);   // already processed, don't redo
        }

        boolean valid;

        try {
            JSONObject attrs = new JSONObject();
            attrs.put("razorpay_order_id", requestDto.getRazorpayOrderId());
            attrs.put("razorpay_payment_id", requestDto.getRazorpayPaymentId());
            attrs.put("razorpay_signature", requestDto.getRazorpaySignature());
            valid = Utils.verifyPaymentSignature(attrs, keySecret);
        } catch (RazorpayException ex) {
            valid = false;
        }

        payment.setRazorpayPaymentId(requestDto.getRazorpayPaymentId());
        payment.setPaymentStatus(valid ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        return toResponseDto(paymentRepository.save(payment));
    }

    private PaymentResponseDto toResponseDto(Payment payment) {
        return new PaymentResponseDto(payment.getRazorpayPaymentId(), payment.getPaymentStatus().name());
    }
}
