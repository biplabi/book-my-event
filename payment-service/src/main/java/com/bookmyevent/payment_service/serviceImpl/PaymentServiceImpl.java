package com.bookmyevent.payment_service.serviceImpl;

import com.bookmyevent.payment_service.entity.Payment;
import com.bookmyevent.payment_service.enums.PaymentStatus;
import com.bookmyevent.payment_service.repository.PaymentRepository;
import com.bookmyevent.payment_service.requestDto.CreateOrderRequestDto;
import com.bookmyevent.payment_service.responseDto.OrderResponseDto;
import com.bookmyevent.payment_service.responseDto.PaymentResponseDto;
import com.bookmyevent.payment_service.service.PaymentService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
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
    public PaymentResponseDto initiatePayment(CreateOrderRequestDto requestDto) {
        // Don't charge twice if booking-service retries an already paid booking
        Optional<Payment> existingPayment = paymentRepository
                .findByBookingIdAndPaymentStatus(requestDto.getBookingId(), PaymentStatus.SUCCESS);
        if(existingPayment.isPresent()) {
            return toResponseDto(existingPayment.get());
        }

        Payment payment = Payment.builder()
                .transactionId(UUID.randomUUID().toString())
                .bookingId(requestDto.getBookingId())
                .userId(requestDto.getUserId())
                .amount(requestDto.getBookingAmount())
                .paymentStatus(processWithGateway(requestDto))
                .build();
        Payment savedPayment = paymentRepository.save(payment);

        return toResponseDto(savedPayment);
    }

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

    // Mock gateway until a real payment provider is integrated
    private PaymentStatus processWithGateway(CreateOrderRequestDto requestDto) {
        return PaymentStatus.SUCCESS;
    }

    private PaymentResponseDto toResponseDto(Payment payment) {
        return new PaymentResponseDto(payment.getTransactionId(), payment.getPaymentStatus().name());
    }
}
