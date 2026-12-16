import { motion } from 'framer-motion'
import { CheckCircle2, Minus, Plus } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Alert } from '@/components/ui/Alert'
import { Button } from '@/components/ui/Button'
import { useAuth } from '@/features/auth/hooks/useAuth'
import type { EventSummary, TicketType } from '@/features/events/types'
import { formatPrice, lowestPrice, seatsLeft } from '@/features/events/utils/format'
import { ApiError } from '@/lib/api-client'
import { cn } from '@/lib/cn'
import { bookingsApi } from '../api/bookings.api'
import type { Booking } from '../types'

const ease = [0.22, 1, 0.36, 1] as const

const tierLabels: Record<TicketType['type'], string> = {
  GENERAL: 'General',
  PREMIUM: 'Premium',
  VIP: 'VIP',
}

export function TicketsPanel({
  event,
  onBooked,
}: {
  event: EventSummary
  onBooked?: () => void
}) {
  const { token } = useAuth()
  const [quantities, setQuantities] = useState<Partial<Record<TicketType['type'], number>>>({})
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [booking, setBooking] = useState<Booking | null>(null)

  const tiers = [...event.ticketTypes].sort((a, b) => Number(a.price) - Number(b.price))
  const price = lowestPrice(event)
  const seats = seatsLeft(event)

  const selectedTiers = tiers
    .map((tier) => ({
      tier,
      quantity: quantities[tier.type] ?? 0,
    }))
    .filter((item) => item.quantity > 0)

  const totalTickets = selectedTiers.reduce((sum, item) => sum + item.quantity, 0)
  const totalAmount = selectedTiers.reduce(
    (sum, item) => sum + item.quantity * Number(item.tier.price),
    0,
  )

  function updateQuantity(type: TicketType['type'], delta: number, max: number) {
    setError(null)
    setQuantities((prev) => {
      const next = Math.min(max, Math.max(0, (prev[type] ?? 0) + delta))
      return { ...prev, [type]: next }
    })
  }

  async function handleBook() {
    if (!token || totalTickets === 0 || submitting) return
    setError(null)
    setSubmitting(true)
    try {
      const res = await bookingsApi.create(token, {
        eventId: event.id,
        tickets: selectedTiers.map(({ tier, quantity }) => ({
          ticketType: tier.type,
          quantity,
          price: Number(tier.price),
        })),
      })
      setBooking(res.data)
      setQuantities({})
      if (res.success && res.data.status === 'PAYMENT_SUCCESS') {
        toast.success(res.message)
      } else {
        toast.info(res.message)
      }
      onBooked?.()
    } catch (err) {
      const message =
        err instanceof ApiError ? err.message : 'Could not complete your booking. Please try again.'
      setError(message)
      toast.error(message)
    } finally {
      setSubmitting(false)
    }
  }

  if (booking) {
    return (
      <div className="rounded-2xl border border-paper/10 bg-ink-900 p-5">
        <div className="flex items-start gap-3">
          <CheckCircle2 className="mt-0.5 size-5 shrink-0 text-emerald-400" aria-hidden />
          <div className="min-w-0">
            <h2 className="font-display text-[28px] leading-none text-paper">Booking confirmed</h2>
            <p className="mt-1.5 text-sm text-paper/60">
              Booking #{booking.id} · {booking.status}
            </p>
          </div>
        </div>

        <dl className="mt-5 space-y-2 border-t border-paper/10 pt-4 text-sm">
          <div className="flex items-center justify-between gap-3">
            <dt className="text-paper/55">Total paid</dt>
            <dd className="font-semibold text-paper tabular-nums">
              {Number(booking.totalAmount) === 0
                ? 'Free'
                : formatPrice(Number(booking.totalAmount))}
            </dd>
          </div>
          {booking.paymentReference && (
            <div className="flex items-center justify-between gap-3">
              <dt className="text-paper/55">Reference</dt>
              <dd className="font-mono text-xs text-paper/80">{booking.paymentReference}</dd>
            </div>
          )}
        </dl>

        <Button
          type="button"
          variant="secondary"
          className="mt-5 w-full"
          onClick={() => setBooking(null)}
        >
          Book more tickets
        </Button>
      </div>
    )
  }

  return (
    <div className="rounded-2xl border border-paper/10 bg-ink-900 p-5">
      <div className="flex items-baseline justify-between gap-3">
        <h2 className="font-display text-[28px] leading-none text-paper">Tickets</h2>
        {tiers.length > 0 && (
          <p className="text-sm text-paper/55">
            {price === 0 ? 'Free' : price !== null && `from ${formatPrice(price)}`}
          </p>
        )}
      </div>

      {tiers.length === 0 ? (
        <p className="mt-4 text-sm text-paper/50">Tickets haven&apos;t been released yet.</p>
      ) : (
        <ul className="mt-5 space-y-2.5">
          {tiers.map((tier, i) => {
            const left = tier.availableSeatCount ?? 0
            const soldOut = left === 0
            const pct = tier.seatCount ? (left / tier.seatCount) * 100 : 0
            const qty = quantities[tier.type] ?? 0
            const label = tierLabels[tier.type] ?? tier.type

            return (
              <motion.li
                key={tier.type}
                initial={{ opacity: 0, x: 12 }}
                animate={{ opacity: 1, x: 0 }}
                transition={{ duration: 0.4, delay: 0.3 + i * 0.07, ease }}
                className={cn(
                  'rounded-xl border p-4 transition-colors',
                  soldOut
                    ? 'border-paper/[0.06] opacity-60'
                    : qty > 0
                      ? 'border-brand/60 bg-brand/[0.06]'
                      : 'border-paper/10 bg-paper/[0.02]',
                )}
              >
                <div className="flex items-baseline justify-between gap-3">
                  <p className="font-medium text-paper">{label}</p>
                  <p className="text-lg font-semibold tracking-tight text-paper tabular-nums">
                    {Number(tier.price) === 0 ? 'Free' : formatPrice(Number(tier.price))}
                  </p>
                </div>
                <div className="mt-3 flex items-center gap-3">
                  <div className="h-1 flex-1 overflow-hidden rounded-full bg-paper/10">
                    <motion.div
                      className={cn('h-full rounded-full', pct < 20 ? 'bg-brand' : 'bg-paper/60')}
                      initial={{ width: 0 }}
                      animate={{ width: `${pct}%` }}
                      transition={{ duration: 0.8, delay: 0.4 + i * 0.07, ease }}
                    />
                  </div>
                  <p
                    className={cn(
                      'font-mono text-[11px] whitespace-nowrap tabular-nums',
                      soldOut ? 'text-signal' : 'text-paper/45',
                    )}
                  >
                    {soldOut
                      ? 'Sold out'
                      : `${left.toLocaleString()} of ${tier.seatCount.toLocaleString()} left`}
                  </p>
                </div>

                {!soldOut && (
                  <div className="mt-3 flex items-center justify-between border-t border-paper/[0.06] pt-3">
                    <span className="label-mono text-paper/45">Quantity</span>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        aria-label={`Decrease ${label} tickets`}
                        disabled={qty === 0 || submitting}
                        onClick={() => updateQuantity(tier.type, -1, left)}
                        className="grid size-7 place-items-center rounded-lg border border-paper/15 text-paper/80 transition hover:border-paper/35 hover:text-paper disabled:cursor-not-allowed disabled:opacity-35"
                      >
                        <Minus className="size-3.5" aria-hidden />
                      </button>
                      <span
                        className="w-6 text-center font-mono text-sm text-paper tabular-nums"
                        aria-live="polite"
                      >
                        {qty}
                      </span>
                      <button
                        type="button"
                        aria-label={`Increase ${label} tickets`}
                        disabled={qty >= left || submitting}
                        onClick={() => updateQuantity(tier.type, 1, left)}
                        className="grid size-7 place-items-center rounded-lg border border-paper/15 text-paper/80 transition hover:border-paper/35 hover:text-paper disabled:cursor-not-allowed disabled:opacity-35"
                      >
                        <Plus className="size-3.5" aria-hidden />
                      </button>
                    </div>
                  </div>
                )}
              </motion.li>
            )
          })}
        </ul>
      )}

      {error && <Alert className="mt-4">{error}</Alert>}

      {tiers.length > 0 && seats > 0 && (
        <div className="mt-5 space-y-3 border-t border-paper/10 pt-4">
          <div className="flex items-baseline justify-between gap-3">
            <span className="text-sm text-paper/55">
              {totalTickets === 0
                ? 'Select tickets above'
                : `${totalTickets} ${totalTickets === 1 ? 'ticket' : 'tickets'} selected`}
            </span>
            {totalTickets > 0 && (
              <span className="text-lg font-semibold text-paper tabular-nums">
                {totalAmount === 0 ? 'Free' : formatPrice(totalAmount)}
              </span>
            )}
          </div>
          <Button
            type="button"
            className="w-full"
            disabled={totalTickets === 0}
            loading={submitting}
            onClick={handleBook}
          >
            {totalTickets === 0
              ? 'Book tickets'
              : totalAmount === 0
                ? `Book ${totalTickets} ${totalTickets === 1 ? 'ticket' : 'tickets'}`
                : `Book · ${formatPrice(totalAmount)}`}
          </Button>
        </div>
      )}

      {tiers.length > 0 && (
        <p className="mt-4 label-mono text-paper/40">
          {seats === 0 ? 'This event is sold out' : `${seats.toLocaleString()} seats left in total`}
        </p>
      )}
    </div>
  )
}
