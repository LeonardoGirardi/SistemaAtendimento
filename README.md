# Helpdesk — Support Ticketing System

A full-stack support desk: customers open tickets, attach files and exchange messages with
support agents, who triage, reply and resolve them. Spring Boot REST API, Angular SPA,
PostgreSQL, all containerized.

**`docker compose up` is the only setup step.**

<p align="center">
  <img src="docs/screenshots/dashboard-agent.png" alt="Agent dashboard listing tickets by status" width="90%">
</p>

---

## Quick start

```bash
git clone https://github.com/LeonardoGirardi/SistemaAtendimento.git
cd SistemaAtendimento
docker compose up -d --wait
```

| | |
|---|---|
| **Application** | <http://localhost:4200> |
| **API docs (Swagger UI)** | <http://localhost:8080/swagger-ui.html> |
| **Health** | <http://localhost:8080/actuator/health> |

Sign in as an agent with the password generated on first start:

```bash
docker compose logs api | grep -A3 "GENERATED password"
```

Or set your own in advance: `ADMIN_PASSWORD=... docker compose up -d`.
Customers register themselves from the sign-up page.

> No `.env` is required — every setting has a working development default.
> Copy `.env.example` to `.env` to change any of them.

---

## Architecture

```
                   ┌──────────────────────────────┐
  browser ────────▶│ web  ·  nginx                │
                   │  Angular 22 SPA              │
                   │  /api/* ──┐ reverse proxy    │
                   └───────────┼──────────────────┘
                               ▼
                   ┌──────────────────────────────┐
                   │ api  ·  Spring Boot 4.2      │
                   │  controllers → services      │
                   │  → repositories              │
                   │  stateless JWT, BCrypt       │
                   └───────────┬──────────────────┘
                               ▼
                   ┌──────────────────────────────┐
                   │ db   ·  PostgreSQL 16        │
                   │  schema owned by Flyway      │
                   └──────────────────────────────┘
```

The SPA is served same-origin and nginx proxies `/api` to the API, so the browser never
deals with CORS and the frontend image needs no rebuild to point at a different host.

### Stack

| Layer | Choice |
|---|---|
| API | Java 21, Spring Boot 4.2, Spring Security 7, Spring Data JPA, Hibernate 7 |
| Database | PostgreSQL 16, schema versioned with Flyway |
| Auth | Stateless JWT (HMAC-SHA256), BCrypt password hashing |
| Frontend | Angular 22, TypeScript, standalone components, signals, lazy-loaded routes |
| Docs | OpenAPI 3 / Swagger UI |
| Tests | JUnit 5, Mockito, Testcontainers (backend) · Vitest + jsdom (frontend) |
| Delivery | Multi-stage Docker builds, Docker Compose, GitHub Actions |

---

## Features

**Customers** register, open tickets, attach files up to 10 MB, follow the conversation
thread with an agent, and browse the FAQ.

**Agents** see every ticket, reply, move tickets through their lifecycle, download
attachments, publish FAQ entries and review registered customers.

### Ticket lifecycle

```
OPEN ──▶ IN_PROGRESS ──▶ CLOSED
  │            │
  └────────────┴────────▶ CANCELLED

CLOSED and CANCELLED are terminal: no further messages or attachments.
An agent's first reply claims the ticket and moves OPEN → IN_PROGRESS.
```

### Authorization

A customer may only read and write **their own** tickets — enforced in the service layer,
not by hiding UI. Only agents change ticket status, list customers and author FAQ entries.
Registration always creates a customer account, so the public endpoint cannot mint an admin.


### Screens

| | |
|---|---|
| <img src="docs/screenshots/ticket-detail.png" alt="Ticket conversation thread"> | <img src="docs/screenshots/tickets-agent.png" alt="Ticket list with status tabs"> |
| **Ticket thread** — conversation, attachments and the agent's status control | **Ticket list** — open, closed and all, filtered per role |
| <img src="docs/screenshots/login.png" alt="Sign-in screen"> | <img src="docs/screenshots/faq.png" alt="FAQ screen"> |
| **Sign in** | **FAQ** — read-only for customers, authored by agents |

---

## API

`POST /api/auth/login` returns a bearer token; send it as `Authorization: Bearer <token>`.
Full interactive reference at `/swagger-ui.html`.

| Method | Path | Who |
|---|---|---|
| `POST` | `/api/auth/register` | public |
| `POST` | `/api/auth/login` | public |
| `GET` | `/api/auth/me` | authenticated |
| `GET` | `/api/tickets?status=` | agents: all · customers: own |
| `POST` | `/api/tickets` | customer |
| `GET` | `/api/tickets/{id}` | owner or agent |
| `PATCH` | `/api/tickets/{id}/status` | agent |
| `GET` | `/api/tickets/{id}/interactions` | owner or agent |
| `POST` | `/api/tickets/{id}/interactions` | owner or agent |
| `GET` | `/api/tickets/{id}/attachments` | owner or agent |
| `POST` | `/api/tickets/{id}/attachments` | owner or agent |
| `GET` | `/api/attachments/{id}/download` | owner or agent |
| `GET` | `/api/faqs` | authenticated |
| `POST` | `/api/faqs` | agent |
| `GET` | `/api/users/clients` | agent |

Errors come back in one shape, with per-field detail on validation failures:

```json
{
  "timestamp": "2026-12-04T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": { "email": "must be a well-formed email address" }
}
```

---

## Development

### Backend

```bash
cd backend
docker compose up -d db          # just the database
./mvnw spring-boot:run           # API on :8080
./mvnw verify                    # unit + integration tests
```

Integration tests start their own PostgreSQL via Testcontainers, so a Docker daemon is the
only prerequisite.

### Frontend

```bash
cd frontend
npm ci
npm start                        # :4200, proxies /api to :8080
npm test                         # Vitest
npm run build
```

No Node installed? Everything runs in a container:

```bash
docker run --rm -v "$PWD":/work -w /work -u "$(id -u):$(id -g)" \
  -e HOME=/tmp node:22 npm test
```

### Tests

| Suite | Count | Covers |
|---|---|---|
| Backend unit | 25 | ticket lifecycle, terminal-state rules, ownership, registration, upload limits |
| Backend integration | 7 | full journey against real PostgreSQL, role boundaries, auth, validation |
| Frontend unit | 13 | session restore, role derivation, API error mapping, status rules |

---

## Configuration

Every value is an environment variable with a development default. See `.env.example`.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | local postgres | database connection |
| `JWT_SECRET` | dev key | base64 HMAC-SHA256 key — **must** be replaced in production |
| `JWT_EXPIRATION_MINUTES` | `120` | token lifetime |
| `ADMIN_USERNAME` | `admin` | bootstrap agent account |
| `ADMIN_PASSWORD` | *(generated)* | if unset, a random password is generated and logged once |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | browser origins allowed to call the API directly |
| `DEMO_DATA` | `true` | seed a handful of FAQ entries on first start |
| `API_PORT` / `WEB_PORT` | `8080` / `4200` | published ports |

Generate a production key with `openssl rand -base64 32`.

---

## Project history

This started as a **JavaFX desktop application** backed by MySQL, and was rebuilt as a
containerized web application: the domain model and business rules were kept, the delivery
layer was replaced.

The desktop version is preserved at the
[`v1.0-javafx`](https://github.com/LeonardoGirardi/SistemaAtendimento/tree/v1.0-javafx) tag, and its screenshots in [`docs/screenshots/v1-javafx`](docs/screenshots/v1-javafx).

What changed in the rewrite:

- JavaFX + FXML → Angular SPA; `ViewFactory` scene-swapping → a real router, so every
  screen has a linkable, reloadable URL
- hand-written DAOs with manual `EntityManager` transactions → Spring Data repositories
- a static mutable `SessionService` singleton → stateless JWT
- `hibernate.hbm2ddl.auto=update` → explicit Flyway migrations with constraints and indexes
- credentials committed in `persistence.xml` → environment variables
- a hardcoded, publicly documented admin password → configured, or randomly generated and
  logged once
- ownership enforced by which screen was open → enforced in the service layer
- no tests → 45

---

## Roadmap

- Real-time updates over WebSocket instead of refetching
- Object storage for attachments rather than `bytea` columns
- Ticket export to PDF
- Full-text search across tickets and FAQ entries
- English/Portuguese i18n in the UI

---

## License

MIT

**Leonardo Girardi** · [github.com/LeonardoGirardi](https://github.com/LeonardoGirardi)
