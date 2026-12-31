import { CheckCircle2, CircleAlert, Clock3 } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { Button } from '@/components/ui/Button'
import { Spinner } from '@/components/ui/Spinner'
import { formatPrice } from '@/features/events/utils/format'
import type { CheckoutState } from '../hooks/useCheckout'

/** Razorpay amounts are in paise. */
const PAISE_PER_RUPEE = 100

interface CheckoutStatusProps {
  state: Exclude<CheckoutState, { step: 'idle' } | { step: 'starting' }>
  onResume: () => void
  onRecheck: () => void
  onReset: () => void
}

export function CheckoutStatus({ state, onResume, onRecheck, onReset }: CheckoutStatusProps) {
  switch (state.step) {
    case 'paying':
    case 'verifying':
      return (
        <Panel
          title={state.step === 'paying' ? 'Complete your payment' : 'Checking your payment'}
          message={
            state.step === 'paying'
              ? 'Finish paying in the Razorpay window.'
              : 'This only takes a moment. Please keep this page open.'
          }
        >
          <div className="mt-5 grid place-items-center text-paper/40" role="status">
            <Spinner className="size-6" />
          </div>
        </Panel>
      )

    case 'unpaid':
      return (
        <Panel
          icon={CircleAlert}
          iconClassName="text-amber"
          title="Payment not completed"
          message={`Booking #${state.checkout.bookingId} is waiting for payment.`}
        >
          <Button className="mt-5 w-full" onClick={onResume}>
            Pay {formatPrice(state.checkout.amount / PAISE_PER_RUPEE)}
          </Button>
        </Panel>
      )

    case 'confirming':
      return (
        <Panel
          icon={Clock3}
          iconClassName="text-amber"
          title="Confirming your payment"
          message={`We couldn't confirm booking #${state.payment.bookingId} yet. Please don't pay again.`}
        >
          <Button variant="secondary" className="mt-5 w-full" onClick={onRecheck}>
            Check again
          </Button>
        </Panel>
      )

    case 'failed':
      return (
        <Panel
          icon={CircleAlert}
          iconClassName="text-signal"
          title="Payment failed"
          message={state.message}
        >
          <Button className="mt-5 w-full" onClick={onReset}>
            Choose tickets again
          </Button>
        </Panel>
      )

    case 'confirmed': {
      const { booking } = state
      return (
        <Panel
          icon={CheckCircle2}
          iconClassName="text-emerald-400"
          title="Booking confirmed"
          message={`Booking #${booking.id}`}
        >
          <dl className="mt-5 space-y-2 border-t border-paper/10 pt-4 text-sm">
            <div className="flex items-center justify-between gap-3">
              <dt className="text-paper/55">Total paid</dt>
              <dd className="font-semibold text-paper tabular-nums">
                {formatPrice(Number(booking.totalAmount))}
              </dd>
            </div>
            {booking.paymentReference && (
              <div className="flex items-center justify-between gap-3">
                <dt className="text-paper/55">Reference</dt>
                <dd className="font-mono text-xs text-paper/80">{booking.paymentReference}</dd>
              </div>
            )}
          </dl>
          <Button variant="secondary" className="mt-5 w-full" onClick={onReset}>
            Book more tickets
          </Button>
        </Panel>
      )
    }
  }
}

function Panel({
  icon: Icon,
  iconClassName,
  title,
  message,
  children,
}: {
  icon?: LucideIcon
  iconClassName?: string
  title: string
  message: string
  children: ReactNode
}) {
  return (
    <div className="rounded-2xl border border-paper/10 bg-ink-900 p-5" aria-live="polite">
      <div className="flex items-start gap-3">
        {Icon && <Icon className={`mt-0.5 size-5 shrink-0 ${iconClassName}`} aria-hidden />}
        <div className="min-w-0">
          <h2 className="font-display text-[28px] leading-none text-paper">{title}</h2>
          <p className="mt-1.5 text-sm text-paper/60">{message}</p>
        </div>
      </div>
      {children}
    </div>
  )
}
