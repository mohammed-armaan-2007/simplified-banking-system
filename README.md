# simplified-banking-system
# Simplified Banking System — Full Stack Internship Assessment (POC)

A beginner-friendly, two-service Spring Boot + React banking Proof of Concept demonstrating card range transaction routing, SHA-256 PIN hashing, AES-256-GCM card number encryption at rest, H2 persistence, and Spring Security role-based access control.

---

## Project Overview & Problem Statement

In card payment systems, transaction intake and routing are separated from core account validation and ledger processing. This POC simulates that architecture with:

1. **System 1 (`system-1-routing`, port `8081`)** — Validates incoming transaction payloads (`card_number`, `pin`, `amount`, `type`), enforces the Visa-prefix routing rule (cards must start with `4`), and forwards supported requests to System 2 via REST.
2. **System 2 (`system-2-processing`, port `8082`)** — Core banking engine backed by an H2 in-memory database. Validates card existence, verifies SHA-256 PIN hashes, enforces sufficient funds on withdrawals, updates balances, logs every transaction attempt, and protects customer/admin endpoints with Spring Security.
3. **Frontend (`frontend`, port `5173`)** — Responsive React + Vite dashboard supporting **Customer** and **Super Admin** roles.

---

## Key Features

- Card range routing (`4*` accepted, all others declined cleanly)
- SHA-256 PIN hashing (no plain-text PINs stored or logged)
- AES-256-GCM encrypted card PAN storage + masked card display (`4111 **** **** 1111`)
- Withdrawals & Top-ups with balance validation and atomic updates
- Full transaction audit trail (`SUCCESS` and `FAILED` with failure reasons)
- Backend-enforced Role-Based Access Control (`CUSTOMER` vs `SUPER_ADMIN`)
- Modern responsive React UI with KPI cards, tables, status badges, and validation

---

## Technology Stack

- **Backend:** Java 17 (LTS), Spring Boot 3.3.5, Spring Web, Spring Security, Spring Data JPA, Jakarta Validation
- **Database:** H2 in-memory SQL database
- **Build & Testing:** Apache Maven, JUnit 5, Spring Boot Test, MockMvc, MockRestServiceServer
- **Frontend:** React 18, Vite 5, Modern Responsive CSS

---

## Architecture & Transaction Flow

See [docs/architecture.md](docs/architecture.md) for the full diagram and security design.

1. Customer submits a transaction (`card_number`, `pin`, `amount`, `type`) in React (or via `curl`/Postman).
2. React sends `POST http://localhost:8081/transaction` to **System 1**.
3. System 1 validates required fields, ensures `amount > 0`, ensures `type` is `"withdraw"` or `"topup"`, and checks that `card_number` starts with `4`.
4. System 1 forwards supported requests to `POST http://localhost:8082/process` on **System 2**.
5. System 2 checks card existence, compares the SHA-256 hash of the PIN, verifies balance (for withdrawals), updates the H2 balance, and saves the transaction record.
6. System 2 returns the result to System 1, which returns it to React.

---

## Installation Requirements

- **Java 17 JDK** (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)
- **Node.js 18+ & npm** (`node -v`, `npm -v`)
- **Git** (`git --version`)

---

## How to Run the Project

Open **three terminals** from the project root (`simplified-banking-system`):

### 1. Start System 2 (Processing & Core Bank — Port `8082`)
```bash
cd system-2-processing
mvn spring-boot:run
```

### 2. Start System 1 (Transaction Routing — Port `8081`)
```bash
cd system-1-routing
mvn spring-boot:run
```

### 3. Start the React Frontend (Port `5173`)
```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser.

---

## Fictional Demo Credentials

| Role | Username | Password | Card Number | PIN | Starting Balance |
|------|----------|----------|-------------|-----|------------------|
| **Customer** | `alice` | `password123` | `4111111111111111` | `1234` | `$1,000.00` |
| **Customer** | `bob` | `password123` | `4222222222222222` | `5678` | `$250.00` |
| **Super Admin** | `admin` | `admin123` | N/A | N/A | N/A |

---

## API Documentation & curl Examples

See [docs/api-documentation.md](docs/api-documentation.md) for all request/response schemas and `curl` commands, or import [docs/postman_collection.json](docs/postman_collection.json) directly into Postman.

Quick smoke test:
```bash
# Top-up via System 1 -> System 2
curl -X POST http://localhost:8081/transaction \
  -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":100.00,"type":"topup"}'

# Check Alice's balance (Customer role)
curl -u alice:password123 http://localhost:8082/balance

# View Admin Dashboard summary (Super Admin role)
curl -u admin:admin123 http://localhost:8082/admin/dashboard
```

---

## Running Automated Tests

```bash
# Run System 2 tests
cd system-2-processing
mvn test

# Run System 1 tests
cd ../system-1-routing
mvn test
```

See [docs/test-cases.md](docs/test-cases.md) for the complete 18-case verification matrix.

---

## Screenshots

Store UI screenshots inside `docs/screenshots/` for submission.

---

## Known Limitations & Future Improvements

- **SHA-256 PIN Hashing Limitation:** The assessment explicitly requires SHA-256 for PIN hashing. In a real production banking system, fast unsalted SHA-256 is vulnerable to brute-force attacks—especially on 4-digit PINs. Production systems must use **Argon2id / bcrypt / PBKDF2**, Hardware Security Modules (**HSM**), account lockout / rate limiting, and **PCI-DSS** compliance controls.
- **Demo Authentication:** HTTP Basic over local HTTP is used for simplicity. Production systems should use **HTTPS/TLS** with **OAuth2 / OIDC / JWT** short-lived tokens.
- **Persistence:** Uses H2 in-memory storage, so data resets on restart. Production requires PostgreSQL/MySQL with Flyway/Liquibase migrations.
- **Inter-Service Security:** Production deployments should enforce mTLS or signed service tokens between System 1 and System 2.

