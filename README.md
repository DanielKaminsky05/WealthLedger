# WealthLedger Portfolio API

A small, production-style **Spring Boot 3 / Java 21** service for managing client investment
portfolios: advisors, clients, accounts, securities, trades, derived positions, and allocation
summaries with drift against a risk-profile target mix. Built as a focused demonstration of Java,
Spring, SQL, security, testing and CI.

[![CI](https://github.com/DanielKaminsky05/WealthLedger/actions/workflows/ci.yml/badge.svg)](https://github.com/DanielKaminsky05/WealthLedger/actions/workflows/ci.yml)

## What it does

- **CRUD** for advisors, clients, accounts and securities.
- **Trade lifecycle**: `POST /accounts/{id}/trades` validates and saves a trade as `PENDING`
  (rejecting a `BUY` with insufficient cash or a `SELL` larger than the held position with **HTTP
  422** and a clear error body). `POST /trades/{id}/settle` moves it to `SETTLED`, updating cash and
  the position in a single `@Transactional` call.
- **Positions**: `GET /accounts/{id}/positions` returns each holding with market value, unrealized
  P&L and % of the account.
- **Client summary**: `GET /clients/{id}/summary` returns total value, asset-class allocation %, and
  drift versus the risk profile's target mix.
- **Security**: roles `ADMIN`, `ADVISOR`, `CLIENT` via **HTTP Basic or JWT** (`POST /auth/login`
  issues a bearer token). An advisor sees only their own clients; a client sees only their own
  accounts — enforced in the **service layer** and tested.
- **Realized P&L**: settling a SELL writes a ledger entry (proceeds vs average cost);
  `GET /accounts/{id}/realized-pnl` returns the ledger and running total. Accounts and trades use
  optimistic locking (`@Version`) so concurrent settlement can't double-apply.
- **Audit**: every write is recorded to an `audit_log` table.
- **Nightly batch job**: a `@Scheduled` job loads prices from a CSV, updates securities, and logs
  how many rows it updated or rejected (bad rows are skipped, not fatal).

## Tech stack

| Area | Choice |
|------|--------|
| Language / runtime | Java 21 |
| Framework | Spring Boot 3.3 (Web, Data JPA, Security, Validation, Actuator) |
| Database | PostgreSQL 16, schema managed by **Flyway** |
| API docs | springdoc-openapi — Swagger UI at `/swagger-ui` |
| Tests | JUnit 5, Mockito, **Testcontainers** (real Postgres) |
| Coverage | JaCoCo |
| Packaging / CI | Docker, docker-compose, GitHub Actions |

## Architecture

```
            HTTP (JSON, HTTP Basic auth)
                      │
        ┌─────────────▼──────────────┐
        │        Controllers         │  advisor · client · account · securities
        │   (@RestController, DTOs)   │  trade · position · summary · audit
        └─────────────┬──────────────┘
                      │  request/response records + Bean Validation
        ┌─────────────▼──────────────┐
        │          Services          │  business rules, trade validation,
        │  (@Service, @Transactional) │  allocation math, access scoping, audit
        └─────────────┬──────────────┘
                      │
        ┌─────────────▼──────────────┐
        │       Repositories         │  Spring Data JPA
        └─────────────┬──────────────┘
                      │
        ┌─────────────▼──────────────┐
        │        PostgreSQL          │  Flyway V1 schema + V2 seed
        └────────────────────────────┘

Cross-cutting: SecurityConfig (roles) · AccessGuard (service-layer scoping) ·
GlobalExceptionHandler (consistent ApiError JSON) · AuditService ·
PriceLoadJob (@Scheduled nightly CSV import)
```

## Run it

### With Docker Compose (app + Postgres)

```bash
docker compose up --build
```

Then open:

- Swagger UI: http://localhost:8080/swagger-ui
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

Flyway creates the schema and seeds demo data on first boot, and `DataInitializer` creates the demo
users below.

### Demo users (HTTP Basic)

| Username | Password | Role | Scope |
|----------|----------|------|-------|
| `admin` | `admin123` | ADMIN | everything |
| `advisor1` | `advisor123` | ADVISOR | clients of advisor 1 (Eleanor, Devon, Harpreet) |
| `advisor2` | `advisor123` | ADVISOR | clients of advisor 2 (Sofia, James) |
| `client1` | `client123` | CLIENT | client 1's accounts only |

## Example requests

```bash
# Log in to get a JWT, then call endpoints with the bearer token
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"advisor1","password":"advisor123"}' | jq -r .token)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/clients

# ...or just use HTTP Basic (both work)
# List securities (any authenticated user)
curl -u admin:admin123 http://localhost:8080/securities

# Advisor 1 lists their clients (scoped to advisor 1 only)
curl -u advisor1:advisor123 http://localhost:8080/clients

# Advisor 2 trying to read advisor 1's client -> 403 Forbidden
curl -i -u advisor2:advisor123 http://localhost:8080/clients/1

# Place a BUY trade (saved as PENDING)
curl -u advisor1:advisor123 -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","quantity":10,"price":231.50,"tradeDate":"2026-12-16"}' \
  http://localhost:8080/accounts/1/trades

# Settle it (updates cash + position transactionally)
curl -u advisor1:advisor123 -X POST http://localhost:8080/trades/51/settle

# A BUY with insufficient cash -> 422 with a clear error body
curl -i -u advisor1:advisor123 -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL","side":"BUY","quantity":100000,"price":231.50,"tradeDate":"2026-12-16"}' \
  http://localhost:8080/accounts/1/trades
# { "code": "INSUFFICIENT_CASH", "message": "...", "path": "/accounts/1/trades", "timestamp": "..." }

# Positions with market value, unrealized P&L and % of account
curl -u advisor1:advisor123 http://localhost:8080/accounts/1/positions

# Client summary: total value, allocation % and drift vs target mix
curl -u advisor1:advisor123 http://localhost:8080/clients/1/summary

# Realized P&L ledger and running total for an account
curl -u advisor1:advisor123 http://localhost:8080/accounts/1/realized-pnl

# Audit trail (ADMIN only)
curl -u admin:admin123 "http://localhost:8080/audit?entity=Trade&entityId=51"

# Build & git metadata (public)
curl http://localhost:8080/actuator/info
```

Every response carries an `X-Request-Id` header (generated if absent) that is also written to the
log line for that request, so a call can be traced end to end.

## Tests & coverage

```bash
mvn verify
```

This runs the Mockito unit tests (Surefire) and the Testcontainers integration/security tests
(Failsafe, which spins up a throwaway Postgres), then writes a JaCoCo report to
`target/site/jacoco/index.html`.

- **Unit tests (Mockito):** trade validation & settlement math, allocation/drift math, position
  valuation, access-scoping rules, and the CSV price-load batch job (including bad-row handling).
- **Integration tests (Testcontainers Postgres):** the full `trade → settle → position` flow and the
  client summary, against a real database with Flyway migrations applied.
- **Security tests:** prove an advisor cannot read another advisor's client (**403**), a client
  cannot read another client's account (403), and role/URL rules hold.

| Metric | Value |
|--------|-------|
| REST endpoints | 29 |
| Tests | 105 (56 unit + 49 integration/security), all passing |
| Line coverage (JaCoCo) | ~88% line / ~88% instruction |
| Flyway migrations / tables | 3 / 9 |
| Batch rows per run | 23 processed → 20 updated, 3 rejected |

## Swagger UI

![Swagger UI](docs/swagger-ui.png)

> To capture this screenshot: `docker compose up --build`, open http://localhost:8080/swagger-ui,
> authorize with `admin` / `admin123`, and save the page image to `docs/swagger-ui.png`.

## Batch job

`PriceLoadJob` runs nightly (cron `0 0 2 * * *`, configurable via `APP_BATCH_PRICE_LOAD_CRON`). It
reads `src/main/resources/data/prices.csv`, updates `security.last_price` / `price_date`, and logs a
summary. Rows with a missing symbol, an unknown symbol, or a negative/unparseable price are skipped
and logged — a bad row never crashes the run. The shipped sample CSV has 23 rows (20 valid, 3 bad)
to demonstrate this.

## Domain model

- **Advisor** → owns many **Clients**
- **Client** (risk profile: `CONSERVATIVE` 30/60/10, `BALANCED` 60/35/5, `GROWTH` 85/10/5 —
  equity / fixed income / cash) → owns many **Accounts**
- **Account** (`TFSA` / `RRSP` / `NON_REG`, cash balance) → has **Trades** and **Positions**
- **Security** (`EQUITY` / `FIXED_INCOME` / `CASH`, last price)
- **Trade** (`BUY` / `SELL`, `PENDING` / `SETTLED` / `REJECTED`)
- **Position** (derived from settled trades: quantity, average cost)
- **RealizedPnl** (ledger entry per settled SELL: proceeds, cost basis, realized gain/loss)
- **AuditLog** (who, action, entity, entityId, timestamp)

## Future work (out of scope here)

Real-time market-data feeds, a front-end, OAuth2 / refresh tokens on top of the current JWT auth,
multi-tenant microservices and Kubernetes deployment.
