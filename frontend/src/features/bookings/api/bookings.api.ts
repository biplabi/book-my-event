import { apiRequest } from '@/lib/api-client'
import type { ApiResponse } from '@/types/api'
import type { Booking, Checkout, CreateBookingRequest, VerifyPaymentRequest } from '../types'

// Requests go through the dev-server proxy, which strips `/booking-service`.
const BASE = '/booking-service'

export const bookingsApi = {
  async create(token: string, body: CreateBookingRequest, signal?: AbortSignal) {
    return apiRequest<ApiResponse<Checkout>>(`${BASE}/bookings`, {
      method: 'POST',
      token,
      body,
      signal,
    })
  },

  /** Rejects with a 402 `ApiError` when the payment failed. */
  async verify(token: string, body: VerifyPaymentRequest) {
    return apiRequest<ApiResponse<Booking>>(`${BASE}/bookings/verify`, {
      method: 'POST',
      token,
      body,
    })
  },
}
