# Banking App: REST API

[![CI](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml/badge.svg)](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml)
[![Coverage](https://img.shields.io/badge/coverage-%E2%89%A580%25%20lines-brightgreen)](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml)

**Live demo:** https://banking-app-api-54xq.onrender.com/swagger-ui.html  
Log in with `POST /api/auth/login` as `demo` / `demo12345` (customer) or `admin` / `admin12345`, then click **Authorize** and paste the `accessToken`.  
_Free hosting: the first visit after a quiet spell can take about a minute while the app wakes up. Demo data resets on restart._

A secure banking REST API built with **Spring Boot 4, Java 25, Spring Security (JWT), Spring Data JPA
(Hibernate), Flyway and MySQL**. Customers log in, manage their own accounts, deposit, withdraw,
**transfer funds safely** and download **paged statements**. Transfers can be retried without paying twice,
and simultaneous updates can never overwrite each other.

## Features

- **Login with JWT**: register, log in, and send the access token with every request
- **Customers only see their own accounts**; admins see all of them. Someone else's account looks like it
  doesn't exist (404), so account numbers can't be probed
- **Create, view and list** bank accounts; deleting accounts is admin-only
- **Deposit and withdraw**, with checks for positive amounts and enough balance
- **Transfer funds** between accounts in a single database transaction (all or nothing)
- **Safe retries (idempotency keys)**: send an `Idempotency-Key` header with a transfer. If the network fails
  and the client retries with the same key, it gets the original result and the money moves only once
- **No lost updates (optimistic locking)**: every account has a version number. If two requests change the
  same account at the same moment, the second gets `409 Conflict` instead of silently overwriting the balance
- **Versioned database migrations with Flyway**: the schema lives in
  [`db/migration`](src/main/resources/db/migration), and Hibernate only validates it
- **Transaction history** for every account: deposits, withdrawals, and incoming and outgoing transfers
- **Account statements**: filter by date range and transaction type, page through results, and get total
  credits, total debits and net change for the period
- **Exact money arithmetic** using `BigDecimal`, never `double`
- **Request validation** with Bean Validation (`@Valid`, `@NotNull`, `@Positive`, `@Digits`): an invalid body
  gets a 400 listing every bad field, e.g. `"fieldErrors": {"amount": "must be greater than 0"}`
- **Audit log** of every deposit, withdrawal, transfer and replayed transfer, written only after the database
  transaction commits, so a failed or rolled-back transfer never appears as done
- **Consistent JSON errors** with the right HTTP status (400, 401, 403, 404, 409, 500)
- **Interactive API docs** with Swagger UI (OpenAPI 3)
- **50 automated tests**: service rules with Mockito, end-to-end API tests, login and ownership, validation,
  audit logging, idempotent transfers and parallel deposits. CI runs them on H2 **and on a real MySQL 9.7**,
  and a **Testcontainers** test starts its own MySQL 9.7 to check the Flyway migrations and transfers
- **Demo mode**: runs without MySQL, preloaded with sample users, accounts and transactions
- **Docker** image and Docker Compose setup (API + MySQL), and a health endpoint at `/actuator/health`
- **Fast startup:** the image ships a Java 25 AOT cache, so the app starts in about 2.6 s instead of 6 s (measured in CI on every build)

## Screenshots

Running the API and calling it from Swagger UI:

| API overview | Fund transfer | Transaction history |
|---|---|---|
| ![Swagger UI](docs/screenshots/swagger-overview.png) | ![Transfer](docs/screenshots/transfer.png) | ![Transactions](docs/screenshots/transactions.png) |

**Account statement** with totals and paging:

<img src="docs/screenshots/statement.png" alt="Account statement in Swagger UI" width="600">

## Tech stack

Java 25 · Spring Boot 4.2 · Spring Security (OAuth2 resource server, JWT) · Spring Data JPA (Hibernate) · Flyway · MySQL 9.7 · H2 · Bean Validation · Swagger (springdoc) · Lombok · Maven · JUnit 5 / Mockito · Testcontainers · JaCoCo · Docker · GitHub Actions

## Running locally

### Quick start (no database setup)

```bash
git clone https://github.com/Ashutosh-Gupta84/Banking-App.git
cd Banking-App
SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run
```

Open http://localhost:8080: it redirects to Swagger UI. Log in with `POST /api/auth/login`, click
**Authorize** and paste the `accessToken`.

| Demo login | Password | Role |
|---|---|---|
| `demo` | `demo12345` | Customer with two accounts |
| `admin` | `admin12345` | Admin, sees every account |
| `priya`, `amit` | `priya12345`, `amit12345` | Other customers to send money to |

### With Docker (API + MySQL)

```bash
DB_PASSWORD=choose-a-password docker compose up --build
```

### With your own MySQL

**Prerequisites:** Java 25 and MySQL running on `localhost:3306`.

```bash
# create the database once (Flyway creates the tables on first start)
mysql -u root -p -e "CREATE DATABASE banking_app;"

# database credentials come from environment variables, not the code
export DB_USERNAME=root        # optional, defaults to root
export DB_PASSWORD=your-password
export JWT_SECRET=any-random-text-at-least-32-characters-long

./mvnw spring-boot:run         # starts on http://localhost:8080
```

Interactive API docs: http://localhost:8080/swagger-ui.html

To run all tests (no MySQL needed, the integration tests use H2):

```bash
./mvnw verify
```

`verify` also writes a JaCoCo coverage report to `target/site/jacoco/index.html` and fails the build if line
coverage drops below 80% (it is about 82% now). CI shows the numbers in the run summary.

## API

Every endpoint except register and login needs `Authorization: Bearer <accessToken>`.

| Method | Endpoint | Body | Description |
|---|---|---|---|
| POST | `/api/auth/register` | `{ "username": "asha", "password": "secret123" }` | Create a customer login |
| POST | `/api/auth/login` | same | Returns `accessToken` (valid for 1 hour) |
| GET | `/api/auth/me` | none | Who am I |
| POST | `/api/accounts` | `{ "accountHolderName": "Ravi", "balance": 1000.00 }` | Open an account owned by you (`balance` defaults to 0) |
| GET | `/api/accounts` | none | Your accounts (admins: all accounts) |
| GET | `/api/accounts/{id}` | none | Get one account |
| PUT | `/api/accounts/{id}/deposit` | `{ "amount": 500.00 }` | Deposit money |
| PUT | `/api/accounts/{id}/withdraw` | `{ "amount": 200.00 }` | Withdraw money |
| POST | `/api/accounts/transfer` | `{ "fromAccountId": 1, "toAccountId": 2, "amount": 250.00 }` | Transfer from your account to any account. Optional `Idempotency-Key` header |
| GET | `/api/accounts/{id}/transactions` | none | Transaction history, newest first |
| GET | `/api/accounts/{id}/statement` | none | Paged statement with totals (see below) |
| DELETE | `/api/accounts/{id}` | none | Delete an account and its history (admin only) |

**Example**

```bash
# log in (demo mode) and keep the token
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"demo","password":"demo12345"}' | jq -r .accessToken)

curl localhost:8080/api/accounts -H "Authorization: Bearer $TOKEN"
# [{"id":1,"accountHolderName":"Ravi Sharma","balance":32500.00}, ...]

# transfer with an idempotency key: sending it twice moves the money once
curl -X POST localhost:8080/api/accounts/transfer -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -H "Idempotency-Key: 7f9c2b1e" \
  -d '{"fromAccountId":1,"toAccountId":3,"amount":100}'

curl localhost:8080/api/accounts/1/transactions -H "Authorization: Bearer $TOKEN"
# [{"id":3,"type":"TRANSFER_OUT","amount":250.00,"balanceAfter":750.00,"relatedAccountId":2,...}]
```

### Account statement

`GET /api/accounts/{id}/statement?from=2026-01-01&to=2026-01-31&type=DEPOSIT&page=0&size=20`

| Parameter | Default | Notes |
|---|---|---|
| `from`, `to` | last 30 days | ISO dates, both inclusive |
| `type` | all | `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN` or `TRANSFER_OUT` |
| `page`, `size` | `0`, `20` | `size` is 1 to 100 |

```json
{
  "accountId": 1, "accountHolderName": "Ravi Sharma",
  "from": "2026-11-09", "to": "2026-12-09", "type": null,
  "totalCredits": 8000.00, "totalDebits": 5500.00, "netChange": 2500.00,
  "page": 0, "size": 20, "totalElements": 3, "totalPages": 1,
  "transactions": [ { "type": "TRANSFER_OUT", "amount": 3000.00, "balanceAfter": 27500.00, ... } ]
}
```

The totals cover the whole date range, whatever page or type you ask for.

### Errors

Every error has the same shape:

```json
{
  "timestamp": "2026-12-08T23:45:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient balance in account 1",
  "path": "/api/accounts/1/withdraw"
}
```

| Situation | Status |
|---|---|
| No token, expired token, or wrong password | 401 Unauthorized |
| Customer tries an admin-only action | 403 Forbidden |
| Account id doesn't exist, or belongs to someone else | 404 Not Found |
| Username already taken, idempotency key reused for a different transfer, or two updates at the same moment | 409 Conflict |
| Amount missing, zero, negative, or more than 2 decimals | 400 Bad Request |
| Withdrawal or transfer larger than the balance | 400 Bad Request |
| Transfer to the same account | 400 Bad Request |
| Missing or invalid JSON body | 400 Bad Request |
| Statement `from` after `to`, bad `type`, or page size out of range | 400 Bad Request |

## Architecture

```mermaid
flowchart LR
    C[Client / Swagger UI] -->|Bearer JWT| F[Spring Security<br/>JWT filter]
    F --> AC[AuthController]
    F --> AcC[AccountController]
    AC --> AS[AuthService]
    AcC --> AA[AccountAccess<br/>owner or admin]
    AcC --> SVC[AccountService]
    AcC --> TS[TransferService<br/>Idempotency-Key]
    TS --> SVC
    AS --> R[(Spring Data JPA<br/>repositories)]
    SVC --> R
    TS --> R
    R --> DB[(MySQL<br/>schema by Flyway)]
```

**A transfer, step by step**

```mermaid
sequenceDiagram
    participant C as Client
    participant T as TransferService
    participant DB as MySQL
    C->>T: POST /transfer + Idempotency-Key
    T->>DB: same key seen before?
    alt key already used
        DB-->>T: stored result
        T-->>C: same response again, no money moves
    else new key
        T->>DB: update both balances (lower account id first, @Version check)
        T->>DB: insert both transactions and the key record
        T-->>C: 200 with the result
    end
    Note over T,DB: a concurrent update fails the @Version check and returns 409
```

## Project structure

```
src/main/java/com/ashutosh/banking
├── config/       OpenAPI info, demo data loader
├── controller/   REST endpoints (accounts, auth)
├── security/     JWT setup, login, ownership checks
├── service/      Business rules (validation, balance checks, idempotent transfers)
├── repository/   Spring Data JPA repositories
├── entity/       Account, Transaction, AppUser, TransferRecord JPA entities
├── dto/          Request/response objects (accounts, transfers, history, errors)
├── mapper/       Entity ⇄ DTO mapping
└── exception/    Custom exceptions + global JSON error handler
```

## Deploy

[`render.yaml`](render.yaml) deploys the Docker image to [Render](https://render.com) in demo mode:
**New > Blueprint**, pick this repository, and apply. Render generates the `JWT_SECRET`. The demo data
resets on every restart.

> **Upgrading a database from version 1?** The schema is now managed by Flyway. Start from an empty
> database, or point Flyway at your existing one with `spring.flyway.baseline-on-migrate=true`.

## License

[MIT](LICENSE)
