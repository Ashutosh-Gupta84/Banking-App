# Banking App: REST API

[![CI](https://github.com/AlAshutosh/Banking-App/actions/workflows/ci.yml/badge.svg)](https://github.com/AlAshutosh/Banking-App/actions/workflows/ci.yml)

A banking REST API built with **Spring Boot, Spring Data JPA (Hibernate) and MySQL**.
You can create accounts, deposit, withdraw, view and delete accounts. Inputs are validated
and errors come back as clear JSON.

## Features

- **Create, view, list and delete** bank accounts
- **Deposit and withdraw**, with checks for positive amounts and enough balance
- **Exact money arithmetic** using `BigDecimal`, never `double`
- **Consistent JSON errors** with the right HTTP status (400, 404, 500)
- **Unit tests** for the account rules (no database needed)

## Tech stack

Java 17 · Spring Boot 3 · Spring Data JPA · MySQL · Lombok · Maven · JUnit 5 / Mockito

## Running locally

**Prerequisites:** Java 17 or newer, and MySQL running on `localhost:3306`.

```bash
git clone https://github.com/AlAshutosh/Banking-App.git
cd Banking-App

# create the database once (tables are created automatically)
mysql -u root -p -e "CREATE DATABASE banking_app;"

# database credentials come from environment variables, not the code
export DB_USERNAME=root        # optional, defaults to root
export DB_PASSWORD=your-password

./mvnw spring-boot:run         # starts on http://localhost:8080
```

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
| DELETE | `/api/accounts/{id}` | none | Delete an account |

**Example**

```bash
curl -X POST localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"accountHolderName":"Ravi","balance":1000}'
# {"id":1,"accountHolderName":"Ravi","balance":1000.00}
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
| Withdrawal larger than the balance | 400 Bad Request |
| Missing or invalid JSON body | 400 Bad Request |

## Project structure

```
src/main/java/com/example/banking_app
├── controller/   REST endpoints
├── service/      Business rules (validation, balance checks)
├── repository/   Spring Data JPA repository
├── entity/       Account JPA entity
├── dto/          AccountDto, AmountRequest, ErrorResponse
├── mapper/       Entity ⇄ DTO mapping
└── exception/    Custom exceptions + global JSON error handler
```

> **Upgrading an existing database?** `balance` changed from `double` to `DECIMAL(19,2)`.
> Hibernate's `ddl-auto=update` does not change existing column types. If you have old data, run
> `ALTER TABLE accounts MODIFY balance DECIMAL(19,2) NOT NULL;`
