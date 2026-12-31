import type { TicketType } from '@/features/events/types'

export type BookingStatus =
  | 'CREATED'
  | 'PAYMENT_PENDING'
  | 'PAYMENT_SUCCESS'
  | 'PAYMENT_FAILED'
  | 'SEAT_CONFLICT'
  | 'CANCELLED'
  | 'REFUNDED'

/** A booking awaiting payment, with what Razorpay Checkout needs to collect it. */
export interface Checkout {
  bookingId: number
  status: BookingStatus
  orderId: string
  /** In the currency's smallest unit (paise for INR). */
  amount: number
  currency: string
  keyId: string
}

export interface VerifyPaymentRequest {
  bookingId: number
  razorpayOrderId: string
  razorpayPaymentId: string
  razorpaySignature: string
}

export interface TicketRequest {
  ticketType: TicketType['type']
  quantity: number
  price?: number
}

export interface CreateBookingRequest {
  eventId: number
  tickets: TicketRequest[]
}

export interface BookingTicket {
  id: number
  ticketType: TicketType['type']
  quantity: number
  price: number
}

export interface Booking {
  id: number
  userId: number
  eventId: number
  tickets: BookingTicket[]
  status: BookingStatus
  totalAmount: number
  paymentReference: string | null
  createdAt: string
}
