package com.bookmyevent.booking_service.serviceImpl;

import com.bookmyevent.booking_service.entity.Booking;
import com.bookmyevent.booking_service.entity.Ticket;
import com.bookmyevent.booking_service.enums.BookingStatus;
import com.bookmyevent.booking_service.enums.TicketTypeEnum;
import com.bookmyevent.booking_service.exception.BookingNotAllowedException;
import com.bookmyevent.booking_service.exception.ResourceNotFoundException;
import com.bookmyevent.booking_service.feign.EventServiceClient;
import com.bookmyevent.booking_service.feign.PaymentServiceClient;
import com.bookmyevent.booking_service.repository.BookingRepository;
import com.bookmyevent.booking_service.requestDto.*;
import com.bookmyevent.booking_service.responseDto.*;
import com.bookmyevent.booking_service.service.BookingService;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BookingServiceImpl implements BookingService {

    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private EventServiceClient eventServiceClient;
    @Autowired
    private PaymentServiceClient paymentServiceClient;
    @Autowired
    private BookingRepository bookingRepository;

    @Override
    public CheckoutResponseDto bookEvent(BookingRequestDto requestDto, Long userId) {
        EventResponseDto event = validateBookingRequestDto(requestDto);
        Booking booking = Booking.builder()
                .userId(userId)
                .eventId(requestDto.getEventId())
                .tickets(requestDto.getTickets().stream()
                        .map(ticketDto -> modelMapper.map(ticketDto, Ticket.class))
                        .toList()
                )
                .totalAmount(calculateTotalAmount(requestDto.getTickets(), event))
                .paymentReference(null)
                .status(BookingStatus.PAYMENT_PENDING)
                .build();
        booking = bookingRepository.save(booking);
        List<SeatReservationDto> seats = toReservationDto(requestDto.getTickets());

        try {
            eventServiceClient.decreaseBookedSeats(requestDto.getEventId(), seats);
        } catch (FeignException ex) {
            log.warn("The seat reservation failed for booking id: " + booking.getId(), ex);
            booking.setStatus(BookingStatus.SEAT_CONFLICT);
            booking = bookingRepository.save(booking);
            throw new BookingNotAllowedException("Seats are no longer available!");
        }

        try {
            OrderResponseDto orderResponse = paymentServiceClient.createRazorpayOrder(
              new CreateOrderRequestDto(booking.getId(), booking.getTotalAmount(), userId)
            ).getData();

            return CheckoutResponseDto.builder()
                    .bookingId(booking.getId())
                    .status(booking.getStatus())
                    .orderId(orderResponse.getOrderId())
                    .amount(orderResponse.getAmount())
                    .currency(orderResponse.getCurrency())
                    .keyId(orderResponse.getKeyId())
                    .build();
        } catch (FeignException ex) {
            log.error("Order creation failed for booking id: {}", booking.getId(), ex);
            failAndRelease(booking);
            throw new BookingNotAllowedException("Payment order creation failed. Please try again.");
        }
    }

    @Override
    public BookingResponseDto confirmBooking(VerifyPaymentRequestDto requestDto, Long userId) {
        // Another user's booking is reported as missing, so its existence isn't revealed.
        Booking booking = bookingRepository.findById(requestDto.getBookingId())
                .filter(found -> found.getUserId().equals(userId))
                .orElseThrow( () -> new ResourceNotFoundException("Booking not found with id: " + requestDto.getBookingId()));

        PaymentResponseDto responseDto;
        try{
            responseDto = paymentServiceClient.verifyPayment(requestDto).getData();
        } catch (FeignException ex) {
            log.error("Verify failed for booking id: {}", requestDto.getBookingId(), ex);
            return modelMapper.map(booking, BookingResponseDto.class);   // unknown: stays PENDING
        }

        if ("SUCCESS".equals(responseDto.getPaymentStatus())) {
            booking.setStatus(BookingStatus.PAYMENT_SUCCESS);
            booking.setPaymentReference(responseDto.getTransactionId());
            booking = bookingRepository.save(booking);
        } else {
            failAndRelease(booking);
        }

        return modelMapper.map(booking, BookingResponseDto.class);
    }


    @Override
    public List<BookingResponseDto> getAllBookings() {
        return bookingRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(booking -> modelMapper.map(booking, BookingResponseDto.class))
                .toList();
    }

    private EventResponseDto validateBookingRequestDto(BookingRequestDto requestDto) {
        try{
            EventResponseDto event = eventServiceClient.getEventById(requestDto.getEventId()).getData();
            if(null == event){
                throw new ResourceNotFoundException("Event not found with id: " + requestDto.getEventId());
            }
            if(!"PUBLISHED".equals(event.getStatus())) {
                throw new BookingNotAllowedException("Event is not open for booking!");
            }
            if(null != event.getTicketTypes() && null != requestDto.getTickets()){
                Map<TicketTypeEnum, Integer> availableTypes = event.getTicketTypes().stream()
                        .collect(Collectors.toMap(TicketTypeResponseDto::getType, TicketTypeResponseDto::getAvailableSeatCount));

                for(TicketRequestDto ticket : requestDto.getTickets()) {
                    Integer available = availableTypes.get(ticket.getTicketType());
                    if(available == null) {
                        throw new BookingNotAllowedException("This event doesn't offer " + ticket.getTicketType() + " tickets!");
                    }
                    if(ticket.getQuantity() > available) {
                        throw new ResourceNotFoundException("Requested tickets are not available of type: " + ticket.getTicketType());
                    }
                }
            }
            return event;
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Event not found with id: " + requestDto.getEventId());
        }
    }

    private BigDecimal calculateTotalAmount(List<TicketRequestDto> tickets, EventResponseDto event) {
        Map<TicketTypeEnum, BigDecimal> ticketPricing = event.getTicketTypes().stream()
                .collect(Collectors.toMap(TicketTypeResponseDto::getType, TicketTypeResponseDto::getPrice));

        return tickets.stream()
                .map(t -> ticketPricing.get(t.getTicketType())
                        .multiply(BigDecimal.valueOf(t.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private PaymentResponseDto initiatePayment(Booking booking) {
        PaymentRequestDto paymentRequestDto = new PaymentRequestDto(
                booking.getId(),
                booking.getTotalAmount(),
                booking.getUserId()
        );

        try {
            return paymentServiceClient.initiatePayment(paymentRequestDto).getData();
        } catch (FeignException ex) {
            log.error("Payment initiation failed for booking id: {}", booking.getId(), ex);
            return null;
        }
    }

    private Booking failAndRelease(Booking booking) {
        int updated = bookingRepository.changeStatus(
                booking.getId(), BookingStatus.PAYMENT_PENDING, BookingStatus.PAYMENT_FAILED
        );
        if(updated == 0) {
            log.info("Skipping seat release for booking id: {}, status: {}", booking.getId(), booking.getStatus());
            return booking;
        }
        booking.setStatus(BookingStatus.PAYMENT_FAILED);
        booking = bookingRepository.save(booking);
        try {
            eventServiceClient.increaseBookedSeats(booking.getEventId(), toReservationDtoFromEntity(booking.getTickets()));
        } catch (Exception ex) {
            log.error("Seat release failed for booking id: {}", booking.getId(), ex);
        }
        return booking;
    }

    private List<SeatReservationDto> toReservationDto(List<TicketRequestDto> tickets) {
        return tickets.stream()
                .map(ticket -> SeatReservationDto.builder()
                        .type(ticket.getTicketType())
                        .quantity(ticket.getQuantity())
                        .build())
                .toList();
    }

    private List<SeatReservationDto> toReservationDtoFromEntity(List<Ticket> tickets) {
        return tickets.stream()
                .map(ticket -> SeatReservationDto.builder()
                        .type(ticket.getTicketType())
                        .quantity(ticket.getQuantity())
                        .build())
                .toList();
    }
}
