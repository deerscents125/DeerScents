# DEER SCENTS Trusted Server Payment & Withdrawal Architecture

This Android client intentionally **does not** embed JazzCash or Easypaisa merchant secrets, nor does it credit purchased coins from screenshots or client-side confirmations.

## Server-Side Requirements Before Enabling Live Payments

1. **Merchant Credentials (Secret Manager / Cloud Functions Only)**
   - JazzCash Merchant ID, Password, Integrity Salt
   - Easypaisa Store ID & Hash Key
   - Never store any merchant salt or secret inside the Android app or `BuildConfig`.

2. **Cloud Function Webhook Verification Flow**
   - Customer selects a package (`Rs. 100`, `Rs. 500`, `Rs. 1,000`, `Rs. 5,000`) -> creates `/coinPurchaseRequests/{requestId}` with status `pending_server_verification`.
   - Cloud Function creates a signed checkout payload and opens the provider payment session.
   - Provider callback posts HMAC-SHA256 / SecureHash payload to your HTTPS Cloud Function endpoint.
   - Cloud Function verifies HMAC signature, matches `amountPkr`, checks idempotency (`status == "pending_server_verification"`), and inside a single Firestore Admin SDK transaction:
     - Updates `/coinPurchaseRequests/{requestId}` to `verified_credited` with `providerReference`.
     - Increments `users/{uid}.purchasedCoins`, `totalPurchasedCoins`, and `deerCoins`.
     - Appends an immutable `PURCHASE` ledger entry under `users/{uid}/coinTransactions`.

3. **Cash Withdrawal Lock**
   - `AppSettings.cashWithdrawalEnabled` is locked to `false` in both Kotlin UI and `firestore.rules` until legal counsel, EMI/PSP compliance, and a regulated payout rail are integrated on the backend.
