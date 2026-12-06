# Wallet Top-up App

A digital wallet where users add money using **Razorpay** or **Stripe**, then spend it inside the app by sending money to other users or paying bills.

The main focus of this project is third party payment gateway integration done the right way: the order is created on the server, the payment is verified with signatures, webhooks act as a backup and the wallet is never credited twice for the same payment.

> Runs in test mode. No real money is charged.

## Tech stack

| Layer | Tech |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Data JPA, Bean Validation |
| Payments | Razorpay Java SDK, Stripe Java SDK |
| Database | H2 (default), MySQL (profile `mysql`) |
| Frontend | Angular 20, Bootstrap 5 |
| Build | Maven, Angular CLI |

## Features

- Wallet dashboard with balance and recent transactions
- Add money with Razorpay (checkout popup) or Stripe (hosted checkout page)
- Server side payment verification
  - Razorpay: HMAC SHA256 signature check
  - Stripe: checkout session status fetched from Stripe
- Webhooks for both gateways with signature verification
- Idempotent credit: verify API + webhook for the same payment credits only once
- Send money to another wallet user
- Pay bills from wallet balance (demo billers)
- Full transaction history (ledger) with pagination

## How a top-up works

```mermaid
sequenceDiagram
    participant U as User (Angular)
    participant S as Wallet Service
    participant R as Razorpay

    U->>S: POST /api/payments/orders {amount, RAZORPAY}
    S->>R: create order
    R-->>S: order_id
    S-->>U: order_id + key_id (saved as CREATED)
    U->>R: checkout popup, user pays
    R-->>U: payment_id + signature
    U->>S: POST /api/payments/razorpay/verify
    S->>S: HMAC_SHA256(order_id|payment_id, key_secret) == signature ?
    S->>S: mark SUCCESS + credit wallet
    S-->>U: new balance
    R->>S: webhook payment.captured (already SUCCESS, skipped)
```

Stripe follows the same idea. The server creates a Checkout Session, the user is redirected to Stripe, comes back to `/payment/stripe/success?session_id=...`, and the server asks Stripe whether that session is really paid before crediting.

## Project structure

```
wallet-topup-app/
├── backend/
│   └── src/main/java/com/govind/wallet/
│       ├── config/        properties, CORS, gateway clients, demo data
│       ├── controller/    REST endpoints
│       ├── dto/           request / response records
│       ├── entity/        User, Wallet, WalletTransaction, PaymentOrder
│       ├── enums/
│       ├── exception/     custom exceptions + global handler
│       ├── gateway/       PaymentGateway interface, Razorpay and Stripe implementations
│       ├── repository/
│       ├── service/       wallet, payment and webhook logic
│       └── util/          HMAC signature and money helpers
└── frontend/
    └── src/app/
        ├── core/          models, services, interceptor
        ├── features/      dashboard, add-money, stripe-success, send-money, pay-bill, transactions
        └── shared/        navbar, transaction list
```

## Getting started

### Prerequisites

- Java 21
- Maven 3.9+
- Node 20+ and npm
- Razorpay account (test mode) and Stripe account (test mode). Both are free and give test keys without KYC.

### 1. Get test keys

**Razorpay:** Dashboard → switch to Test Mode → Account & Settings → API Keys → Generate Test Key.

**Stripe:** Dashboard → turn on Test mode → Developers → API keys → copy the Secret key (`sk_test_...`).

### 2. Run the backend

```bash
cd backend

export RAZORPAY_KEY_ID=rzp_test_xxxx
export RAZORPAY_KEY_SECRET=xxxx
export STRIPE_SECRET_KEY=sk_test_xxxx

mvn spring-boot:run
```

Runs on `http://localhost:8080`. Three demo users (Govind, Rahul, Priya) are created on startup with empty wallets.

See `backend/.env.example` for all variables. To use MySQL instead of H2:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:walletdb`, user `sa`).

### 3. Run the frontend

```bash
cd frontend
npm install
npm start
```

Open `http://localhost:4200`. Use the dropdown in the navbar to switch between demo users.

### 4. Test payment details

| Gateway | Method | Details |
|---|---|---|
| Razorpay | Card | `4111 1111 1111 1111`, any future expiry, any CVV |
| Razorpay | UPI | `success@razorpay` (success) / `failure@razorpay` (failure) |
| Stripe | Card | `4242 4242 4242 4242`, any future expiry, any CVC |
| Stripe | Declined card | `4000 0000 0000 0002` |

Razorpay test card numbers change from time to time, check their docs if one stops working.

## Webhooks (optional)

The app works without webhooks because the frontend calls the verify API. Webhooks cover the case where the user pays and closes the browser before that call.

**Stripe**, using Stripe CLI:

```bash
stripe listen --forward-to localhost:8080/api/webhooks/stripe
# copy the whsec_... it prints into STRIPE_WEBHOOK_SECRET
```

**Razorpay**: expose port 8080 with a tunnel (ngrok, cloudflared), then add a webhook in Dashboard → Webhooks:

- URL: `https://<your-tunnel>/api/webhooks/razorpay`
- Secret: any value, same as `RAZORPAY_WEBHOOK_SECRET`
- Events: `payment.captured`, `payment.failed`

## API

All wallet and payment APIs expect the header `X-User-Id` (demo replacement for an auth token).

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users` | Demo users |
| GET | `/api/wallet` | Wallet balance |
| GET | `/api/wallet/transactions?page=0&size=10` | Transaction history |
| POST | `/api/wallet/transfer` | Send money `{receiverEmail, amount, note}` |
| POST | `/api/wallet/pay-bill` | Pay bill `{billType, accountNumber, amount}` |
| POST | `/api/payments/orders` | Create top-up order `{amount, gateway}` |
| POST | `/api/payments/razorpay/verify` | Verify Razorpay payment |
| POST | `/api/payments/stripe/confirm` | Confirm Stripe payment `{sessionId}` |
| POST | `/api/webhooks/razorpay` | Razorpay webhook |
| POST | `/api/webhooks/stripe` | Stripe webhook |

## Design notes

**Why is the order created on the backend?**
The amount comes from our server, so a user can't change ₹500 to ₹5 in the browser.

**Why verify the signature?**
The browser can send anything. Razorpay signs `order_id|payment_id` with our key secret, which only the server knows. If our HMAC matches theirs, the payment is genuine. The comparison is constant time.

**Why webhooks?**
If the user closes the tab right after paying, the verify call never happens. The gateway still calls our webhook, so the wallet still gets credited.

**How is double credit avoided?**
Each `PaymentOrder` row is locked (`SELECT ... FOR UPDATE`) before crediting. If it is already `SUCCESS`, the credit is skipped. So verify + webhook, or a webhook retried by the gateway, credit only once.

**Concurrent balance updates**
Wallet rows are locked while updating, and transfers lock both wallets in user id order to avoid deadlocks. `@Version` on the wallet adds optimistic locking as a second guard.

**Adding another gateway**
Gateways implement the `PaymentGateway` interface and are picked by `PaymentGatewayResolver` (strategy pattern). PayPal or Paytm would be one new class.

**Money**
Stored as `BigDecimal` with scale 2, sent to gateways in the smallest unit (paise).

## Running tests

```bash
cd backend
mvn test
```

Covers signature verification, idempotent credit, transfers and bill payment.

## Going live

Only configuration changes are needed for the integration itself:

1. Complete business KYC on Razorpay / Stripe
2. Replace test keys with live keys
3. Configure live webhooks

A real wallet that holds user money also needs regulatory approval (in India, an RBI PPI licence). This project is a demo and is not meant for real funds.

## Not included (out of scope for this demo)

- Login / JWT (user is passed as `X-User-Id`)
- Refunds and withdrawals to bank
- Real bill payment integration
