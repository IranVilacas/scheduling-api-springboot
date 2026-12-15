# Scheduling API — Java / Spring Boot

[🇧🇷 Português](README.md) · [🇬🇧 English](README.en.md)

REST **scheduling** API (salon, clinic, office, service provider) built with **Java 21** and **Spring Boot 3**: professionals, services and appointments with **no double-booking**.

Portfolio project by **Iran Vilacas** — Junior Software Developer | Information Systems.

## Features

- **Full CRUD** for professionals, services and appointments
- **Time-conflict detection**: the same professional cannot have two overlapping (non-cancelled) appointments. Back-to-back appointments (one ends at 11:00, the next starts at 11:00) are allowed, and cancelling frees the slot
- **Computed end time**: clients send only the start; `endAt = startAt + service duration`
- Business rules: no booking in the past, inactive professionals/services cannot be booked, unique professional e-mail, professionals/services with appointments cannot be deleted (deactivate with `active=false` instead)
- Appointment lifecycle: `SCHEDULED` → `CANCELLED` or `COMPLETED`
- Appointment filters (professional, status, period) and `activeOnly` on professionals/services
- Bean Validation with standardized JSON errors, including per-field messages
- Health endpoint (`GET /health`)

## Tech stack

- Java 21, Spring Boot 3 (Spring Web, Spring Data JPA, Bean Validation)
- In-memory H2 for development and tests
- PostgreSQL via the `postgres` profile, configured through environment variables
- Maven Wrapper, Docker / Docker Compose and GitHub Actions (build + tests on every push/PR)

## Getting started

Requirements: **JDK 21** (Maven comes via the `./mvnw` wrapper) or Docker.

```bash
# tests (unit + MockMvc/H2 integration)
./mvnw test

# run the API (in-memory H2) at http://localhost:8080
./mvnw spring-boot:run
```

With Docker:

```bash
docker build -t scheduling-api .
docker run -p 8080:8080 scheduling-api
```

With PostgreSQL (API + database via Docker Compose):

```bash
docker compose up --build
```

To run locally against your own PostgreSQL, activate the profile and set the variables:

```bash
SPRING_PROFILES_ACTIVE=postgres \
DB_URL=jdbc:postgresql://localhost:5432/scheduling \
DB_USERNAME=scheduling DB_PASSWORD=scheduling \
./mvnw spring-boot:run
```

> The default Compose passwords are for local development only. In production, set real values via environment/secret and replace `ddl-auto: update` with versioned migrations (Flyway/Liquibase).

## Endpoints

| Method | Route | Description |
| --- | --- | --- |
| GET | `/health` | Health check |
| GET | `/api/professionals` | List professionals (`?activeOnly=true`) |
| POST | `/api/professionals` | Create professional (201 + `Location`) |
| GET | `/api/professionals/{id}` | Get one professional |
| PUT | `/api/professionals/{id}` | Update professional |
| DELETE | `/api/professionals/{id}` | Delete (204; 409 if it has appointments) |
| GET | `/api/services` | List services (`?activeOnly=true`) |
| POST | `/api/services` | Create service (201 + `Location`) |
| GET | `/api/services/{id}` | Get one service |
| PUT | `/api/services/{id}` | Update service |
| DELETE | `/api/services/{id}` | Delete (204; 409 if it has appointments) |
| GET | `/api/appointments` | List appointments. Filters: `professionalId`, `status`, `from`, `to` |
| POST | `/api/appointments` | Book (201; 409 on time conflict) |
| GET | `/api/appointments/{id}` | Get one appointment |
| PUT | `/api/appointments/{id}` | Reschedule/update (only if `SCHEDULED`) |
| PATCH | `/api/appointments/{id}/cancel` | Cancel and free the slot |
| PATCH | `/api/appointments/{id}/complete` | Mark as completed |
| DELETE | `/api/appointments/{id}` | Delete (204) |

### Examples

```bash
# 1) professional
curl -X POST http://localhost:8080/api/professionals \
  -H "Content-Type: application/json" \
  -d '{"name":"Ana Souza","email":"ana@example.com","specialty":"Hair stylist"}'

# 2) 60-minute service
curl -X POST http://localhost:8080/api/services \
  -H "Content-Type: application/json" \
  -d '{"name":"Haircut","durationMinutes":60,"price":80.00}'

# 3) appointment from 10:00 to 11:00 (computed endAt)
curl -X POST http://localhost:8080/api/appointments \
  -H "Content-Type: application/json" \
  -d '{"professionalId":1,"serviceId":1,"clientName":"Test Client",
       "clientEmail":"client@example.com","startAt":"2030-01-10T10:00:00"}'

# trying 10:30 for the same professional -> 409 time conflict
# 11:00 (back-to-back) -> 201
```

### Errors

```json
{
  "timestamp": "2030-01-10T09:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "conflito de horário: o profissional já tem agendamento nesse intervalo (...)",
  "path": "/api/appointments",
  "fieldErrors": {}
}
```

Status codes: `400` validation/invalid JSON (with `fieldErrors`), `404` not found, `409` conflict (time slot, duplicate e-mail, blocked deletion), `422` business rule (past date, inactive, invalid transition). Error messages are in Portuguese.

## How conflict detection works

Two intervals `[start, end)` overlap when `newStart < existingEnd AND newEnd > existingStart`. The `AppointmentRepository` query applies this only to **non-cancelled** appointments of the same professional and, on update, excludes the appointment itself (`excludeId`) — so keeping the same slot never conflicts with itself.

## Project structure

```
src/main/java/com/iranvilacas/scheduling/
├── controller/   # REST (professionals, services, appointments, health)
├── service/      # business rules and time-conflict detection
├── repository/   # Spring Data JPA (+ overlap query)
├── entity/       # Professional, ServiceOffering, Appointment
├── dto/          # validated requests and responses (records)
└── exception/    # standardized errors (400/404/409/422)
src/test/java/... # unit (Mockito) + integration (MockMvc/H2)
```

## Tests

```bash
./mvnw test
```

Coverage includes: `endAt` computation, overlap vs. back-to-back, cancellation freeing the slot, update without self-conflict, past/inactive/not-found, per-field validation, duplicate e-mail and blocked deletion.

## Next steps

- Authentication/authorization (Spring Security + JWT) and roles (admin/professional/client)
- Professional working hours and free-slot search
- Flyway migrations, pagination and OpenAPI/Swagger docs
- Reminders (e-mail/WhatsApp) and explicit time zones (`OffsetDateTime`)
