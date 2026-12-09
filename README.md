# Banking App: REST API

[![CI](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml/badge.svg)](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml)

A banking REST API built with **Spring Boot 4, Java 21, Spring Data JPA (Hibernate) and MySQL**.
It handles accounts, deposits, withdrawals, **fund transfers**, **transaction history** and **paged account
statements**. Inputs are validated, errors come back as clear JSON, and it ships with Docker and a one-click
demo deployment.

## Features

- **Create, view, list and delete** bank accounts
- **Deposit and withdraw**, with checks for positive amounts and enough balance
- **Transfer funds** between accounts in a single database transaction (all or nothing)
- **Transaction history** for every account: deposits, withdrawals, and incoming and outgoing transfers
- **Account statements**: filter by date range and transaction type, page through results, and get total
  credits, total debits and net change for the period
- **Exact money arithmetic** using `BigDecimal`, never `double`
- **Consistent JSON errors** with the right HTTP status (400, 404, 500)
- **Interactive API docs** with Swagger UI (OpenAPI 3)
- **Unit and integration tests**: service rules with Mockito, plus end-to-end API tests on an in-memory H2 database
- **Demo mode**: runs without MySQL, preloaded with sample accounts and transactions
- **Docker** image and Docker Compose setup (API + MySQL), and a health endpoint at `/actuator/health`

## Screenshots

Running the API and calling it from Swagger UI:

| API overview | Fund transfer | Transaction history |
|---|---|---|
| ![Swagger UI](docs/screenshots/swagger-overview.png) | ![Transfer](docs/screenshots/transfer.png) | ![Transactions](docs/screenshots/transactions.png) |

**Account statement** with totals and paging:

<img src="docs/screenshots/statement.png" alt="Account statement in Swagger UI" width="600">

## Tech stack

Java 21 · Spring Boot 4 · Spring Data JPA (Hibernate) · MySQL · H2 · Swagger (springdoc) · Lombok · Maven · JUnit 5 / Mockito · Docker · GitHub Actions

## Running locally

### Quick start (no database setup)

```bash
git clone https://github.com/Ashutosh-Gupta84/Banking-App.git
cd Banking-App
SPRING_PROFILES_ACTIVE=demo ./mvnw spring-boot:run
```

Open http://localhost:8080: it redirects to Swagger UI, with three sample accounts ready to use.

### With Docker (API + MySQL)

```bash
DB_PASSWORD=choose-a-password docker compose up --build
```

### With your own MySQL

**Prerequisites:** Java 21 and MySQL running on `localhost:3306`.

```bash
# create the database once (tables are created automatically)
mysql -u root -p -e "CREATE DATABASE banking_app;"

# database credentials come from environment variables, not the code
export DB_USERNAME=root        # optional, defaults to root
export DB_PASSWORD=your-password

./mvnw spring-boot:run         # starts on http://localhost:8080
```

Interactive API docs: http://localhost:8080/swagger-ui.html

To run all tests (no MySQL needed, the integration tests use H2):

```bash
./mvnw verify
```

## API

Base URL: `http://localhost:8080/api/accounts`

| Method | Endpoint | Body | Description |
|---|---|---|---|
| POST | `/api/accounts` | `{ "accountHolderName": "Ravi", "balance": 1000.00 }` | Create an account (`balance` is optional and defaults to 0) |
| GET | `/api/accounts` | none | List all accounts |
| GET | `/api/accounts/{id}` | none | Get one account |
| PUT | `/api/accounts/{id}/deposit` | `{ "amount": 500.00 }` | Deposit money |
| PUT | `/api/accounts/{id}/withdraw` | `{ "amount": 200.00 }` | Withdraw money |
| POST | `/api/accounts/transfer` | `{ "fromAccountId": 1, "toAccountId": 2, "amount": 250.00 }` | Transfer money between accounts |
| GET | `/api/accounts/{id}/transactions` | none | Transaction history, newest first |
| GET | `/api/accounts/{id}/statement` | none | Paged statement with totals (see below) |
| DELETE | `/api/accounts/{id}` | none | Delete an account and its history |

**Example**

```bash
curl -X POST localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"accountHolderName":"Ravi","balance":1000}'
# {"id":1,"accountHolderName":"Ravi","balance":1000.00}

curl -X POST localhost:8080/api/accounts/transfer \
  -H "Content-Type: application/json" \
  -d '{"fromAccountId":1,"toAccountId":2,"amount":250}'

curl localhost:8080/api/accounts/1/transactions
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
| Account id doesn't exist | 404 Not Found |
| Amount missing, zero, negative, or more than 2 decimals | 400 Bad Request |
| Withdrawal or transfer larger than the balance | 400 Bad Request |
| Transfer to the same account | 400 Bad Request |
| Missing or invalid JSON body | 400 Bad Request |
| Statement `from` after `to`, bad `type`, or page size out of range | 400 Bad Request |

## Project structure

```
src/main/java/com/example/banking_app
├── config/       OpenAPI info, demo data loader
├── controller/   REST endpoints
├── service/      Business rules (validation, balance checks)
├── repository/   Spring Data JPA repositories
├── entity/       Account, Transaction JPA entities
├── dto/          Request/response objects (accounts, transfers, history, errors)
├── mapper/       Entity ⇄ DTO mapping
└── exception/    Custom exceptions + global JSON error handler
```

## Deploy

[`render.yaml`](render.yaml) deploys the Docker image to [Render](https://render.com) in demo mode:
**New > Blueprint**, pick this repository, and apply. The demo data resets on every restart.

> **Upgrading an existing database?** `balance` changed from `double` to `DECIMAL(19,2)`.
> Hibernate's `ddl-auto=update` does not change existing column types. If you have old data, run
> `ALTER TABLE accounts MODIFY balance DECIMAL(19,2) NOT NULL;`

## License

[MIT](LICENSE)
