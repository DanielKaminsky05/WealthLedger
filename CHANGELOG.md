# Changelog

All notable changes to this project are documented here. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- JWT authentication: `POST /auth/login` issues a bearer token (HS256), accepted alongside HTTP
  Basic via a `JwtAuthFilter`.
- Realized P&L ledger: settling a SELL records proceeds vs average cost;
  `GET /accounts/{id}/realized-pnl` returns the ledger and running total (Flyway `V3`).
- Optimistic locking (`@Version`) on accounts and trades to prevent concurrent double-settlement,
  surfaced as `409 CONCURRENT_MODIFICATION`.
- Build and Git metadata exposed via `GET /actuator/info`.
- Request correlation id (`X-Request-Id`) with per-request access logging.
- `404 Not Found` handling for unknown endpoints, returned as the standard error body.
- Expanded test coverage across CRUD, audit, auth, realized-P&L and error paths.

## [1.0.0] - 2026-12-16

### Added
- REST API for advisors, clients, accounts and securities (CRUD, pagination, sorting).
- Trade placement with validation (reject BUY on insufficient cash, SELL on insufficient
  position with `422`) and transactional settlement that updates cash and positions.
- Position valuation (market value, unrealized P&L, % of account) and client allocation
  summary with drift versus risk-profile targets.
- Role-based security (ADMIN / ADVISOR / CLIENT) with service-layer access scoping and an
  audit log of every write.
- Nightly `@Scheduled` CSV price-load batch job that skips and logs bad rows.
- PostgreSQL with Flyway migrations (schema + seed) and springdoc Swagger UI.
- 69 tests (JUnit 5, Mockito, Testcontainers) with JaCoCo coverage.
- Docker, docker-compose and GitHub Actions CI (build, test, Docker image).
