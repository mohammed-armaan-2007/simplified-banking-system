# System 1 — Transaction Routing Service

Spring Boot service running on **port `8081`**.

## Responsibilities

- Exposes `POST /transaction` accepting `card_number`, `pin`, `amount`, and `type` (`withdraw` or `topup`).
- Validates required fields and ensures `amount > 0`.
- Enforces card range routing: only cards starting with `4` are routed to System 2 (`http://localhost:8082/process`).
- Declines unsupported card ranges immediately with `400 Bad Request`.

## Run & Test

```bash
mvn test
mvn spring-boot:run
```

