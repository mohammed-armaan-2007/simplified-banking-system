# System 2 — Card Validation & Transaction Processing Service

Spring Boot service running on **port `8082`** with an H2 in-memory database, SHA-256 PIN hashing, AES-256-GCM card number encryption, and Spring Security role-based access control.

## Endpoints

- `POST /process` — Validates card, verifies SHA-256 PIN hash, checks balance for withdrawals, updates balance, and persists transaction records.
- `GET /auth/me` — Returns authenticated user profile and role.
- `GET /balance` — (`CUSTOMER`) Returns the authenticated customer's balance.
- `GET /transactions` — (`CUSTOMER`) Returns the authenticated customer's own transaction history.
- `GET /admin/transactions` — (`SUPER_ADMIN`) Returns all transactions across the system.
- `GET /admin/dashboard` — (`SUPER_ADMIN`) Returns transaction counts and totals.

## Run & Test

```bash
mvn test
mvn spring-boot:run
```

