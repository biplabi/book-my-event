import type { TicketType } from '@/features/events/types'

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
  status: 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'FAILED' | string
  totalAmount: number
  paymentReference: string | null
  createdAt: string
}
