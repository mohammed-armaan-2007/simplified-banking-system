# API Documentation — Simplified Banking System (POC)

## Base URLs

- **System 1 (Transaction Routing):** `http://localhost:8081`
- **System 2 (Card Validation & Processing):** `http://localhost:8082`

---

## 1. System 1 APIs

### `POST /transaction`
Validates the request payload, verifies the card starts with `4`, and forwards supported transactions to System 2 (`POST /process`).

- **Authentication:** None (cardholder is authenticated using `card_number` + `pin` in System 2).
- **Content-Type:** `application/json`

#### Request Body
```json
{
  "card_number": "4111111111111111",
  "pin": "1234",
  "amount": 100.00,
  "type": "topup"
}
```

#### Success Response (`200 OK`)
```json
{
  "transactionRef": "TXN-8F3A1C90",
  "status": "SUCCESS",
  "message": "Top-up processed successfully.",
  "type": "topup",
  "amount": 100.00,
  "maskedCardNumber": "4111 **** **** 1111",
  "balance": 1100.00,
  "timestamp": "2026-11-30T13:30:00Z"
}
```

#### Error Responses
- `400 Bad Request` — Missing required field, `amount <= 0`, invalid `type`, unsupported card range (does not start with `4`), or insufficient balance.
- `401 Unauthorized` — Invalid PIN.
- `404 Not Found` — Card does not exist.
- `503 Service Unavailable` — System 2 is unreachable.

#### curl Examples
```bash
# Top-up (Success)
curl -X POST http://localhost:8081/transaction \
  -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":100.00,"type":"topup"}'

# Withdrawal (Success)
curl -X POST http://localhost:8081/transaction \
  -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":50.00,"type":"withdraw"}'

# Unsupported Card Range (400 Bad Request)
curl -X POST http://localhost:8081/transaction \
  -H "Content-Type: application/json" \
  -d '{"card_number":"5111111111111111","pin":"1234","amount":50.00,"type":"withdraw"}'
```

---

## 2. System 2 APIs

### `POST /process`
Validates card existence, compares SHA-256 PIN hash, checks balance for withdrawals, updates balance, and records the transaction in H2.

#### Request Body
```json
{
  "card_number": "4111111111111111",
  "pin": "1234",
  "amount": 50.00,
  "type": "withdraw"
}
```

#### curl Example
```bash
curl -X POST http://localhost:8082/process \
  -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":50.00,"type":"withdraw"}'
```

---

### `GET /auth/me`
Verifies HTTP Basic credentials and returns the authenticated user's profile and role (`CUSTOMER` or `SUPER_ADMIN`).

```bash
curl -u alice:password123 http://localhost:8082/auth/me
```

#### Sample Response (`200 OK`)
```json
{
  "username": "alice",
  "fullName": "Alice Johnson",
  "role": "CUSTOMER",
  "maskedCardNumber": "4111 **** **** 1111"
}
```

---

### `GET /balance` (`ROLE_CUSTOMER`)
Returns only the authenticated customer's balance.

```bash
curl -u alice:password123 http://localhost:8082/balance
```

#### Sample Response (`200 OK`)
```json
{
  "username": "alice",
  "fullName": "Alice Johnson",
  "maskedCardNumber": "4111 **** **** 1111",
  "balance": 1000.00,
  "currency": "USD"
}
```

---

### `GET /transactions` (`ROLE_CUSTOMER`)
Returns only the authenticated customer's own transaction history.

```bash
curl -u alice:password123 http://localhost:8082/transactions
```

---

### `GET /admin/transactions` (`ROLE_SUPER_ADMIN`)
Returns all transactions across all accounts (including failed attempts). Returns `403 Forbidden` if called by a `CUSTOMER`.

```bash
curl -u admin:admin123 http://localhost:8082/admin/transactions
```

---

### `GET /admin/dashboard` (`ROLE_SUPER_ADMIN`)
Returns aggregated system KPIs for the Super Admin dashboard. Returns `403 Forbidden` if called by a `CUSTOMER`.

```bash
curl -u admin:admin123 http://localhost:8082/admin/dashboard
```

#### Sample Response (`200 OK`)
```json
{
  "totalTransactions": 3,
  "successfulTransactions": 2,
  "failedTransactions": 1,
  "totalTopupAmount": 500.00,
  "totalWithdrawAmount": 50.00,
  "totalTransactionVolume": 550.00,
  "totalAccountsBalance": 1250.00
}
```

