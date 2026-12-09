# Upholstery Business API

REST API for an upholstery and cleaning business. It handles the full customer workflow: appointments, estimates, invoices, online payments, email notifications and photo galleries.

> Portfolio version of a real-world project. Company names, domains and credentials have been replaced with placeholders.

## Features

- **Authentication**: JWT-based login for administrators, with BCrypt-hashed passwords and an initial admin created at startup from an environment variable.
- **Customers**: create, update and search customers.
- **Estimates and quotes**: build estimates with line items, send them by email, and let customers approve or reject them through a public tracking link.
- **Invoices**: generate invoices from approved estimates, with public payment links.
- **Payments**: online card payments and checkout through Square, with webhook handling for payment notifications.
- **PDF generation**: estimates and invoices exported as PDF (iText 7).
- **Email**: HTML emails for estimates, invoices and payment confirmations, with open/click tracking.
- **Appointments**: scheduling with availability checks and optional Google Calendar sync.
- **Galleries**: image upload and processing for several service categories, stored in Amazon S3.
- **Deployment ready**: `Dockerfile` for Google Cloud Run and an OpenAPI `api-gateway.yaml` for Google Cloud API Gateway.

## Tech stack

| Area | Technology |
|------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.2.1 (Web, Security, Data JPA, Mail) |
| Persistence | Hibernate 6, H2 (local default), MySQL (production) |
| Auth | Spring Security + JWT |
| Payments | Square SDK |
| Storage | AWS SDK v2 (S3) |
| Calendar | Google Calendar API |
| PDF | iText 7 |
| Build | Maven (wrapper included) |
| Deploy | Docker, Google Cloud Run, Google Cloud API Gateway |

## Project structure

```
src/main/java/com/fechup
├── config/       Security, CORS, Square, S3, Google Calendar configuration
├── controller/   REST controllers (admin, auth, estimates, invoices, payments, galleries...)
├── interfaces/   Spring Data JPA repositories
├── jwt/          JWT service and authentication filter
├── modelos/      JPA entities and enums
├── Request/      Request DTOs
├── response/     Response DTOs
└── service/      Business logic (email, PDF, payments, calendar, S3...)
```

## Getting started

### Requirements

- Java 17
- Nothing else. The app uses an in-memory H2 database by default.

### Run locally

```bash
# Linux / macOS
export JWT_SECRET="use-a-long-random-secret-of-at-least-32-characters"
export APP_ADMIN_INITIAL_PASSWORD="choose-a-strong-password"
./mvnw spring-boot:run
```

```powershell
# Windows PowerShell
$env:JWT_SECRET="use-a-long-random-secret-of-at-least-32-characters"
$env:APP_ADMIN_INITIAL_PASSWORD="choose-a-strong-password"
.\mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080`. On first run an administrator is created (`admin@example.com`) using the password you provided. The H2 console is available at `/h2-console`.

> If `./mvnw` is not executable on your system, run `mvn wrapper:wrapper` once, or use your local Maven with `mvn spring-boot:run`.

## Configuration

All secrets are read from environment variables. Nothing sensitive is committed to the repository.

| Variable | Required | Purpose |
|----------|----------|---------|
| `JWT_SECRET` | Yes | Key used to sign JWT tokens |
| `APP_ADMIN_INITIAL_PASSWORD` | Yes | Password for the initial administrator |
| `SQUARE_ACCESS_TOKEN` | No | Square API token (payments). Use a sandbox token for testing |
| `SQUARE_LOCATION_ID` | No | Square location |
| `SQUARE_APPLICATION_ID` | No | Square application |
| `SQUARE_ENVIRONMENT` | No | `sandbox` or `production` |
| AWS credentials, bucket and region | No | Image storage in S3. See `application.properties` for the exact property names |
| `credentials.json` (Google service account) | No | Google Calendar sync. Place it in `src/main/resources/`. It is git-ignored |
| Database settings | No | Defaults to in-memory H2. Override the datasource properties to use MySQL |

Optional integrations degrade gracefully: without Google credentials appointments are stored only in the database, and without Square or S3 settings the related endpoints will not work but the application still starts.

## Docker

```bash
docker build -t upholstery-api .
docker run -p 8080:8080 \
  -e JWT_SECRET=... \
  -e APP_ADMIN_INITIAL_PASSWORD=... \
  upholstery-api
```

## Deployment

The project was deployed on Google Cloud Run behind Google Cloud API Gateway. `api-gateway.yaml` is the OpenAPI definition used by the gateway; replace `YOUR_GATEWAY_HOST` and `YOUR_CLOUD_RUN_HOST` with your own values.

## Security notes

- Never commit `credentials.json`, API keys or `.env` files. The `.gitignore` covers the common cases.
- Always set a unique `JWT_SECRET` per environment. The application will not start without one.
- Use Square sandbox credentials when testing payments.

## License

Shared for portfolio and educational purposes.
