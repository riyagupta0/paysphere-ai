# Payments

> **Test/sandbox mode only.** No live keys, no real money, no raw card data ever stored.

## Provider abstraction

```
PaymentProvider (interface)
 ├── RazorpayPaymentProvider   (Test Mode — portfolio demo)
 └── MockPaymentProvider       (local — simulates the full lifecycle offline)
```

Selected via `PAYMENT_PROVIDER=mock|razorpay`. Mock is the default so the app runs with no
external payment dependency.

## Flow

```mermaid
sequenceDiagram
    participant A as Angular
    participant B as Backend
    participant G as Gateway (Razorpay Test)
    A->>B: confirm approved PO
    B->>B: compute AUTHORITATIVE amount (server-side lines/tax/shipping)
    B->>G: create order (amount)
    B-->>A: safe checkout data only
    A->>G: hosted/test checkout
    G-->>B: webhook (payment event)
    B->>B: verify signature + dedup by event id + idempotency
    B->>B: transactional state transition + PO update + audit + notify
```

The **frontend never determines the payable amount**.

## State machine

```
CREATED → PENDING → AUTHORIZED → CAPTURED → SETTLED
PENDING → FAILED
CAPTURED → PARTIALLY_REFUNDED → REFUNDED
```

Invalid transitions are rejected. Every status change writes a payment event + audit record.

## Reliability rules

- **Idempotency-Key** on create-payment/refund → duplicate requests never create duplicates.
- **Webhook** signature verified; `payment_webhook_events` deduplicates by `provider_event_id`.
- Refund total can **never exceed** captured amount; refunds gated by `REFUND_APPROVE`.
- All payment/refund operations are audited.

## Mandatory test cases (PRD §21.1)

success · failure · pending · duplicate checkout (same idempotency key) · duplicate webhook ·
invalid webhook signature · late webhook (after cancellation) · success after frontend timeout ·
full refund · partial refund · refund exceeding captured (rejected) · frontend amount tampering
(rejected) · unauthorized refund (403) · cross-tenant payment access (denied).
