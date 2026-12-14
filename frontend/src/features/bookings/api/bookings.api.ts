import { apiRequest } from '@/lib/api-client'
import type { ApiResponse } from '@/types/api'
import type { Booking, CreateBookingRequest } from '../types'

// Requests go through the dev-server proxy, which strips `/booking-service`.
const BASE = '/booking-service'

export const bookingsApi = {
  async create(token: string, body: CreateBookingRequest, signal?: AbortSignal) {
    const res = await apiRequest<ApiResponse<Booking>>(`${BASE}/bookings`, {
      method: 'POST',
      token,
      body,
      signal,
    })
    return res.data
  },
}
