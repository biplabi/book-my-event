import { useEffect, useRef, useState } from 'react'
import { useAuth } from '@/features/auth/hooks/useAuth'
import { ApiError } from '@/lib/api-client'
import { bookingsApi } from '../api/bookings.api'
import type { Booking, Checkout, CreateBookingRequest, VerifyPaymentRequest } from '../types'
import { loadRazorpay, type RazorpayConstructor, type RazorpayInstance } from '../utils/razorpay'

const PAYMENT_REQUIRED = 402
/** Matches `--color-brand`; Razorpay's window can't read our CSS variables. */
const BRAND_COLOR = '#e03553'

export type CheckoutState =
  | { step: 'idle' }
  | { step: 'starting' }
  | { step: 'paying'; checkout: Checkout }
  /** The payment window was closed. The same order can still be paid. */
  | { step: 'unpaid'; checkout: Checkout }
  | { step: 'verifying' }
  /** Money may have been taken, so the user must not be asked to pay again. */
  | { step: 'confirming'; payment: VerifyPaymentRequest }
  | { step: 'confirmed'; booking: Booking }
  | { step: 'failed'; message: string }

interface UseCheckoutOptions {
  eventName: string
  /** Called whenever seat availability may have changed. */
  onBookingChange?: () => void
}

export function useCheckout({ eventName, onBookingChange }: UseCheckoutOptions) {
  const { token, user } = useAuth()
  const [state, setState] = useState<CheckoutState>({ step: 'idle' })
  const [error, setError] = useState<string | null>(null)
  const isStarting = useRef(false)
  const razorpay = useRef<RazorpayInstance | null>(null)

  // Leaving the page must not leave the payment window open over another one.
  useEffect(() => () => razorpay.current?.close(), [])

  async function verify(payment: VerifyPaymentRequest) {
    if (!token) return
    setState({ step: 'verifying' })
    try {
      const res = await bookingsApi.verify(token, payment)
      setState(
        res.data.status === 'PAYMENT_SUCCESS'
          ? { step: 'confirmed', booking: res.data }
          : { step: 'confirming', payment },
      )
    } catch (err) {
      // Only a 402 is a definite "not paid". Anything else leaves the outcome unknown.
      setState(
        err instanceof ApiError && err.status === PAYMENT_REQUIRED
          ? { step: 'failed', message: err.message }
          : { step: 'confirming', payment },
      )
    }
    onBookingChange?.()
  }

  function openPaymentWindow(Razorpay: RazorpayConstructor, checkout: Checkout) {
    razorpay.current = new Razorpay({
      key: checkout.keyId,
      amount: checkout.amount,
      currency: checkout.currency,
      order_id: checkout.orderId,
      name: 'BookMyEvent',
      description: eventName,
      prefill: user
        ? {
            name: `${user.firstName} ${user.lastName}`,
            email: user.email,
            contact: String(user.phoneNumber),
          }
        : undefined,
      theme: { color: BRAND_COLOR },
      handler: (payment) =>
        void verify({
          bookingId: checkout.bookingId,
          razorpayOrderId: payment.razorpay_order_id,
          razorpayPaymentId: payment.razorpay_payment_id,
          razorpaySignature: payment.razorpay_signature,
        }),
      modal: { ondismiss: () => setState({ step: 'unpaid', checkout }) },
    })
    setState({ step: 'paying', checkout })
    razorpay.current.open()
  }

  async function start(request: CreateBookingRequest) {
    if (!token || isStarting.current) return
    isStarting.current = true
    setError(null)
    setState({ step: 'starting' })
    try {
      // Loaded before booking, so a blocked script never leaves seats held.
      const Razorpay = await loadRazorpay()
      const res = await bookingsApi.create(token, request)
      onBookingChange?.()
      openPaymentWindow(Razorpay, res.data)
    } catch (err) {
      setState({ step: 'idle' })
      setError(
        err instanceof Error ? err.message : 'Could not start your booking. Please try again.',
      )
    } finally {
      isStarting.current = false
    }
  }

  async function resume() {
    if (state.step !== 'unpaid') return
    // The script is already loaded: it opened this order the first time.
    openPaymentWindow(await loadRazorpay(), state.checkout)
  }

  return {
    state,
    error,
    start,
    resume,
    recheck: () => {
      if (state.step === 'confirming') void verify(state.payment)
    },
    reset: () => setState({ step: 'idle' }),
    clearError: () => setError(null),
  }
}
