# Banking App: REST API

[![CI](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml/badge.svg)](https://github.com/Ashutosh-Gupta84/Banking-App/actions/workflows/ci.yml)

A banking REST API built with **Spring Boot, Spring Data JPA (Hibernate) and MySQL**.
It handles accounts, deposits, withdrawals, **fund transfers** and **transaction history**. Inputs are validated
and errors come back as clear JSON.

## Features

- **Create, view, list and delete** bank accounts
- **Deposit and withdraw**, with checks for positive amounts and enough balance
- **Transfer funds** between accounts in a single database transaction (all or nothing)
- **Transaction history** for every account: deposits, withdrawals, and incoming and outgoing transfers
- **Exact money arithmetic** using `BigDecimal`, never `double`
- **Consistent JSON errors** with the right HTTP status (400, 404, 500)
- **Interactive API docs** with Swagger UI (OpenAPI 3)
- **Unit tests** for the account rules (no database needed)

## Screenshots

Running the API and calling it from Swagger UI:

| API overview | Fund transfer | Transaction history |
|---|---|---|
| ![Swagger UI](docs/screenshots/swagger-overview.png) | ![Transfer](docs/screenshots/transfer.png) | ![Transactions](docs/screenshots/transactions.png) |

## Tech stack

Java 17 · Spring Boot 3 · Spring Data JPA · MySQL · Swagger (springdoc) · Lombok · Maven · JUnit 5 / Mockito

## Running locally

**Prerequisites:** Java 17 or newer, and MySQL running on `localhost:3306`.

```bash
git clone https://github.com/Ashutosh-Gupta84/Banking-App.git
cd Banking-App

# create the database once (tables are created automatically)
mysql -u root -p -e "CREATE DATABASE banking_app;"

# database credentials come from environment variables, not the code
export DB_USERNAME=root        # optional, defaults to root
export DB_PASSWORD=your-password

./mvnw spring-boot:run         # starts on http://localhost:8080
```

Interactive API docs: http://localhost:8080/swagger-ui.html

To run the unit tests:

```bash
./mvnw test -Dtest=AccountServiceImplTest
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

## Project structure

```
src/main/java/com/example/banking_app
├── controller/   REST endpoints
├── service/      Business rules (validation, balance checks)
├── repository/   Spring Data JPA repositories
├── entity/       Account, Transaction JPA entities
├── dto/          Request/response objects (accounts, transfers, history, errors)
├── mapper/       Entity ⇄ DTO mapping
└── exception/    Custom exceptions + global JSON error handler
```

> **Upgrading an existing database?** `balance` changed from `double` to `DECIMAL(19,2)`.
> Hibernate's `ddl-auto=update` does not change existing column types. If you have old data, run
> `ALTER TABLE accounts MODIFY balance DECIMAL(19,2) NOT NULL;`

## License

[MIT](LICENSE)
