# shorten-url

Personal URL Shortener built with **Spring Boot 3**, **Java 21**, **PostgreSQL**, and **Flyway**.  
It provides a REST API to create/manage short URLs plus a redirect endpoint that records click analytics.

## Features

- Create short URLs (deduplicates by original URL)
- Redirect via `/{shortCode}` (HTTP 302)
- Click analytics recorded (referrer, user-agent, IP)
- URL expiration (default TTL configured)
- Cleanup job removes expired URLs on a schedule
- Dockerfile + docker-compose for local development

## Tech Stack

- Java 21
- Spring Boot (Web, Validation, Data JPA)
- PostgreSQL
- Flyway migrations
- Testcontainers (tests)
- Docker / Docker Compose

## Configuration

Default configuration is in `src/main/resources/application.yml`:

- `app.default-ttl`: default time-to-live for a shortened URL (ISO-8601 duration), e.g. `P30D`
- `app.cleanup-cron`: cron for the cleanup scheduler
- `app.base-url`: base URL used to build the returned `shortUrl`

Example (current repo defaults):

- `app.default-ttl: P30D`
- `app.cleanup-cron: "0 0 * * * *"`
- `app.base-url: http://localhost:8080`

## Run locally (Docker Compose)

Prerequisites:
- Docker + Docker Compose

Start:

```bash
docker compose up --build
```

Services:
- App: `http://localhost:8080`
- Postgres: `localhost:5432` (bound to `127.0.0.1`)

## Run locally (without Docker)

Prerequisites:
- Java 21
- Maven
- PostgreSQL running locally

Update your DB settings in `application.yml` if needed, then:

```bash
./mvnw spring-boot:run
```

## API

Base path: `/api/urls`

### Create short URL

`POST /api/urls`

Request body:

```json
{
  "url": "https://example.com/some/long/path"
}
```

Response (example fields):

```json
{
  "shortCode": "abc123",
  "shortUrl": "http://localhost:8080/abc123",
  "originalUrl": "https://example.com/some/long/path",
  "createdAt": "2026-04-12T00:00:00Z",
  "expiresAt": "2026-05-12T00:00:00Z",
  "clickCount": 0
}
```

### Get URL details

`GET /api/urls/{shortCode}`

### Delete URL

`DELETE /api/urls/{shortCode}`

### List URLs (paged)

`GET /api/urls`

Uses Spring Data `Pageable` (e.g. `?page=0&size=20&sort=createdAt,desc`).

### Get analytics stats

`GET /api/urls/{shortCode}/stats`

Returns summary stats such as:
- total clicks
- top referrers
- top user agents

## Redirect

`GET /{shortCode}`

- Responds with `302 Found`
- Adds `Location: <originalUrl>`
- Records a click event using request headers:
  - `Referer`
  - `User-Agent`
  - plus remote IP

## Notes

- Only `http`/`https` URLs are accepted.
- If a short URL is expired, redirect returns `410 Gone`.
- If a short code is not found, redirect returns `404 Not Found`.

## License

Add a license if you plan to open-source this project.