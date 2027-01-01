# payment-service

Creates Razorpay orders and verifies checkout signatures. Runs on port 8084 and is called by `booking-service`.

## Configuration

| Environment variable | Purpose |
|---|---|
| `RAZORPAY_KEY_ID` | Razorpay key id, also returned to the browser to open Checkout |
| `RAZORPAY_KEY_SECRET` | Razorpay key secret, used to create orders and verify signatures |

Use test keys for local development. Never commit the secret.

## Endpoints

| Method and path | Request body | Response data |
|---|---|---|
| `POST /payment/create-order` | `bookingId`, `bookingAmount` (rupees, above zero), `userId` | `orderId`, `amount` (paise), `currency`, `keyId` |
| `POST /payment/verify` | `bookingId`, `razorpayOrderId`, `razorpayPaymentId`, `razorpaySignature` | payment id and status (`SUCCESS` or `FAILED`) |

`/payment/verify` answers 200 for a rejected signature too, so callers must read the payment status. A payment that is no longer `PENDING` is returned unchanged.
