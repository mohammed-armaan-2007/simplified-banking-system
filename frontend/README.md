# Simplified Banking Frontend (React + Vite)

Role-based banking dashboard running on **port `5173`**.

## Features

- Demo login for `CUSTOMER` and `SUPER_ADMIN` roles.
- **Customer Dashboard**: Account balance, personal transaction history, and top-up/withdrawal form routed through System 1 (`http://localhost:8081/transaction`).
- **Super Admin Dashboard**: System-wide summary KPIs and filterable monitoring table backed by System 2 (`http://localhost:8082/admin/*`).

## Run

```bash
npm install
npm run dev
```

