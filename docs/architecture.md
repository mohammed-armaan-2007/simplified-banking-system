# System Architecture — Simplified Banking System (POC)

## 1. High-Level Overview

The Simplified Banking System is split into **three independently runnable parts**:

1. **System 1 — Transaction Routing System** (`system-1-routing`, Spring Boot on port `8081`)
   - Acts as the entry point (card network router / payment gateway) for transaction requests (`POST /transaction`).
   - Validates input fields (`card_number`, `pin`, `amount`, `type`).
   - Checks the card BIN/prefix rule: **only cards starting with `4` are supported**.
   - Rejects unsupported cards immediately with HTTP `400 Bad Request`.
   - Forwards supported transactions via HTTP REST (`POST /process`) to System 2.

2. **System 2 — Card Validation & Transaction Processing System** (`system-2-processing`, Spring Boot on port `8082`)
   - Acts as the core banking engine backed by an **H2 in-memory database**.
   - Processes `POST /process` requests:
     - Looks up the card securely using a salted/indexed card hash and AES-256-GCM encrypted PAN storage.
     - Hashes the incoming PIN with **SHA-256** and compares it to the stored PIN hash (never storing or logging plain-text PINs).
     - Enforces sufficient balance for `"withdraw"` and credits balance for `"topup"`.
     - Persists every transaction attempt (both `SUCCESS` and `FAILED` with failure reason) in H2.
   - Provides role-protected REST APIs using **Spring Security** (HTTP Basic authentication for demo purposes):
     - `GET /auth/me` — Validates login and returns the current user's role and profile.
     - `GET /balance` — `CUSTOMER` role only; returns only the authenticated customer's balance.
     - `GET /transactions` — `CUSTOMER` role only; returns only the authenticated customer's transactions.
     - `GET /admin/transactions` — `SUPER_ADMIN` role only; returns all transactions across all accounts.
     - `GET /admin/dashboard` — `SUPER_ADMIN` role only; returns aggregated transaction counts and totals.

3. **Frontend — Role-Based Banking UI** (`frontend`, React + Vite on port `5173`)
   - Provides a login screen for demo `CUSTOMER` and `SUPER_ADMIN` accounts.
   - **Customer Dashboard**: Shows current balance, personal transaction history, and a Top-Up form (which submits `POST /transaction` to System 1).
   - **Super Admin Dashboard**: Shows system-wide KPI summary cards (total volume, success/failure counts) and a searchable/filterable table of all transactions.

## 2. Architecture Diagram

```
+-----------------------------------+
|      React + Vite Frontend        |
|      http://localhost:5173        |
+----------------+------------------+
                 |
    +------------+------------+
    |                         |
    | POST /transaction       | GET /auth/me, /balance,
    | (Top-up requests)       | /transactions, /admin/*
    v                         v
+------------------------+    +----------------------------------+
| System 1: Routing      |    | System 2: Processing & Core Bank |
| http://localhost:8081  +--->| http://localhost:8082            |
|                        |    |                                  |
| - Request validation   |    | - Card lookup & AES-GCM storage  |
| - Card range check (4) |    | - SHA-256 PIN verification       |
| - REST forwarding      |    | - Balance updates & ledger       |
+------------------------+    | - Spring Security RBAC           |
                              | - H2 In-Memory Database          |
                              +----------------------------------+
```

## 3. End-to-End Transaction Flow

1. Customer submits a transaction (`card_number`, `pin`, `amount`, `type`) from the React UI (or via `curl`/Postman).
2. React sends `POST http://localhost:8081/transaction` to **System 1**.
3. System 1 validates required fields (`card_number`, `pin`, `amount > 0`, `type` in `{"withdraw", "topup"}`).
4. System 1 checks that `card_number` starts with `4`. If not, System 1 declines it immediately (`400 Bad Request`).
5. System 1 forwards the request via `RestClient` / `RestTemplate` to `POST http://localhost:8082/process` on **System 2**.
6. System 2 checks if the card exists in H2.
7. System 2 hashes the submitted PIN with SHA-256 and compares it against the stored hash.
8. For `withdraw`, System 2 checks that `balance >= amount`.
9. System 2 updates the card balance (for valid transactions) and saves a `TransactionRecord` (`SUCCESS` or `FAILED`).
10. System 2 returns the structured transaction result to System 1.
11. System 1 relays the result and HTTP status back to React.
12. React displays the success banner or error message and refreshes the customer's balance and history.

## 4. Security Architecture & Known Limitations (POC)

- **PIN Hashing (SHA-256)**: Implemented as explicitly required by the assessment. Plain-text PINs are never stored in the database and never written to logs.
  - *Real-World Limitation*: Unsalted SHA-256 is too fast against brute-force/rainbow-table attacks (especially for short 4–6 digit PINs). A production banking system must use a slow, salted key-derivation function such as **Argon2id**, **bcrypt**, or **PBKDF2**, combined with **HSM (Hardware Security Module)** PIN blocks, rate-limiting / account lockout after failed attempts, and PCI-DSS compliance controls.
- **Card Data Protection**: Sensitive card numbers (PANs) are encrypted at rest using **AES-256-GCM** and paired with a SHA-256 lookup token plus a masked display string (`4111 **** **** 1111`) for UI and logs.
- **Role-Based Access Control (RBAC)**: Enforced server-side in System 2 via Spring Security (`ROLE_CUSTOMER` vs `ROLE_SUPER_ADMIN`), ensuring customers can never view other customers' data or access `/admin/**` endpoints.

