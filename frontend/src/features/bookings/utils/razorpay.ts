const CHECKOUT_SRC = 'https://checkout.razorpay.com/v1/checkout.js'

/** What Razorpay hands back after a successful payment. */
export interface RazorpayPayment {
  razorpay_order_id: string
  razorpay_payment_id: string
  razorpay_signature: string
}

interface RazorpayOptions {
  key: string
  amount: number
  currency: string
  order_id: string
  name: string
  description: string
  prefill?: { name: string; email: string; contact: string }
  theme: { color: string }
  handler: (payment: RazorpayPayment) => void
  modal: { ondismiss: () => void }
}

export interface RazorpayInstance {
  open: () => void
  close: () => void
}

export type RazorpayConstructor = new (options: RazorpayOptions) => RazorpayInstance

declare global {
  interface Window {
    Razorpay?: RazorpayConstructor
  }
}

let loading: Promise<RazorpayConstructor> | null = null

/** Adds Razorpay's checkout script on first use. A failed load can be retried. */
export function loadRazorpay(): Promise<RazorpayConstructor> {
  loading ??= new Promise<RazorpayConstructor>((resolve, reject) => {
    const script = document.createElement('script')
    const fail = () => {
      loading = null
      script.remove()
      reject(new Error("Couldn't load the payment window. Check your connection and try again."))
    }
    script.src = CHECKOUT_SRC
    script.onload = () => (window.Razorpay ? resolve(window.Razorpay) : fail())
    script.onerror = fail
    document.body.append(script)
  })
  return loading
}
