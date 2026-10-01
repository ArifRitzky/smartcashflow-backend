# Smart Cash Flow: Backend API

REST API for a personal finance app. Users record income and expenses across multiple wallets ("pockets"), and every income is automatically split by user-defined allocation rules (fixed amount or percentage, with nested sub-rules). Monthly reports can be exported as PDF.

The React frontend lives in [smartcashflow-frontend](https://github.com/ArifRitzky/smartcashflow-frontend).

## Tech stack

Java 17, Spring Boot 4.1, Spring Data JPA (Hibernate), PostgreSQL, Lombok, iText 5 (PDF), JUnit 5 + Mockito.

## Features

- Users, wallets (soft delete), and categories (system defaults plus per-user)
- Income/expense transactions with input validation
- **Allocation engine**: on every INCOME, rules run in two passes (fixed amounts first, then percentages), nested rules are applied recursively, leftover goes to the user's default wallet
- **Deficit tracking**: if the remaining balance cannot cover a rule, no partial allocation is made; the shortfall is recorded as `UNRESOLVED` and can be marked `RESOLVED`
- Immutable allocation history with snapshots of rule name and percentage
- Monthly PDF report (summary, wallet balances, transaction list)

## API overview

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/users` | Create user (rejects duplicate email) |
| GET | `/api/users/{id}`, `/api/users/email/{email}` | Fetch user |
| PATCH | `/api/users/{userId}/default-wallet/{walletId}` | Set wallet that receives allocation leftovers |
| POST / GET / DELETE | `/api/wallets`, `/api/wallets/user/{userId}`, `/api/wallets/{id}` | Create, list active, deactivate |
| POST / GET | `/api/categories`, `/api/categories/user/{userId}` | Create, list (defaults + custom) |
| POST | `/api/allocations/rules` | Create rule (exactly one of `persentase` or `fixedNominal`) |
| GET | `/api/allocations/rules/user/{userId}` | Active root rules |
| GET / PATCH | `/api/allocations/deficits/user/{userId}`, `/api/allocations/deficits/{id}/resolve` | Unresolved deficits, resolve |
| POST | `/api/transactions` | Create transaction (INCOME triggers allocation) |
| GET | `/api/transactions/user/{userId}` + `/range?start=&end=`, `/income`, `/expense` | Query transactions |
| GET | `/api/pdf/laporan/{userId}?bulan=&tahun=` | Monthly PDF report |

Validation errors return `400` with `{"error": "..."}`.

## Run locally

Requirements: JDK 17+, PostgreSQL.

```bash
createdb smartcashflow_db

export DB_PASSWORD=your_postgres_password      # required, no default
# optional: DB_URL, DB_USERNAME, CORS_ALLOWED_ORIGIN (see .env.example)

./mvnw spring-boot:run
```

The API starts on `http://localhost:8080`. Spring Boot does not read `.env` files; set the variables in your shell or IDE run configuration.

## Tests

```bash
./mvnw test
```

- Unit tests (JUnit 5 + Mockito, no database needed) cover the allocation engine (fixed and percentage rules, deficit without partial allocation, leftover to default wallet) and transaction validation.
- `postman/SmartCashFlow.postman_collection.json` is an end-to-end API suite with assertions (21 requests: happy path, validation errors, allocation result, deficits, PDF). Import it into Postman and run the whole collection in order against a running server.

## Known limitations

This is a learning project; these are known and not yet addressed:

- **No authentication or authorization.** Any client that knows a `userId` can read that user's data.
- Endpoints accept and return JPA entities directly instead of DTOs.
- EXPENSE transactions are recorded but do not yet reduce any wallet balance.
- Percentage rules are applied to the *remaining* balance in order (so 50% then 50% yields 50% then 25% of the income). Decide whether percentages should instead apply to the income after fixed amounts.
- `ddl-auto=update` instead of migrations (Flyway/Liquibase).
- OCR fields exist on `Transaction` but OCR is not implemented.
