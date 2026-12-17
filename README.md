# URL Shortener Application (SnapLink)

A production-ready **URL Shortener & Click Analytics** backend built with **Java 17, Spring Boot, Spring Data JPA, REST API, and MySQL**, complete with **Swagger/OpenAPI docs**, an interactive **Live Demo Web UI**, **Docker Compose**, and **Render Blueprint (`render.yaml`)** for instant cloud hosting.

---

## Features

- **Shorten Long URLs**: Converts long URLs into compact Base62 short links (`/{shortCode}`) or custom aliases.
- **Click Tracking & Analytics**: Atomically increments click counts on every redirect (`302 Found`) and records click metadata (`clickedAt`, `referrer`, `userAgent`).
- **Link Expiration Support**: Optional expiration window (`expiryDays`) returning `410 Gone` after expiry.
- **RESTful API + Validation**: Structured JSON error responses (`400`, `404`, `409`, `410`) and interactive Swagger UI at `/swagger-ui.html`.
- **Interactive Demo Dashboard (`/`)**: Clean web UI served directly by Spring Boot for shortening links, copying URLs, testing redirects, and inspecting click logs.
- **Cloud & Docker Ready**: Multi-stage `Dockerfile`, `docker-compose.yml` (Spring Boot + MySQL 8.4), and `render.yaml` for live public deployment.

---

## Tech Stack

- **Java 17**
- **Spring Boot 3.4.1** (Web, Data JPA, Validation, Actuator)
- **MySQL 8.4+** (`mysql-connector-j`)
- **Springdoc OpenAPI / Swagger UI**
- **Docker & Docker Compose**

---

## REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/urls` | Create a shortened URL (optional `customAlias`, `expiryDays`) |
| `GET` | `/{shortCode}` | Redirect (`302 Found`) to original URL & increment click count |
| `GET` | `/api/v1/urls` | List all shortened URLs (supports `?search=...`) |
| `GET` | `/api/v1/urls/{shortCode}/stats` | Get total clicks & recent click events |
| `DELETE` | `/api/v1/urls/{shortCode}` | Delete a short URL |
| `GET` | `/api/v1/health` | Service health & summary counters |

### Example `curl`

```bash
curl -X POST http://localhost:8080/api/v1/urls \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://spring.io/projects/spring-boot", "customAlias": "spring"}'
```

---

## Running Locally

### Option 1: Docker Compose (Spring Boot + MySQL 8.4)
```bash
docker compose up --build
```
Open:
- **Live Demo UI**: `http://localhost:8080/`
- **Swagger Docs**: `http://localhost:8080/swagger-ui.html`

### Option 2: Local Maven + MySQL
1. Ensure MySQL Server is running (or execute `sql/schema.sql`).
2. Configure environment variables (or copy `.env.example`):
   ```bash
   export DB_HOST=localhost
   export DB_PORT=3306
   export DB_NAME=url_shortener
   export DB_USER=root
   export DB_PASSWORD=your_password
   ```
3. Run:
   ```bash
   mvn spring-boot:run
   ```

### Option 3: Quick Standalone Demo (No MySQL Required)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

---

## Deploying Live (Free Public Demo URL on Render)

1. Push this repository to your GitHub account (`unnatibuddhiwant10-ui`).
2. Go to [Render Dashboard](https://dashboard.render.com/) -> **New +** -> **Blueprint**.
3. Select this repository — Render automatically detects `render.yaml` and `Dockerfile`, builds the Java Spring Boot service, and gives you a live public URL (`https://<your-service>.onrender.com`).
4. *(Optional)* To connect an external managed MySQL database on Render, remove `SPRING_PROFILES_ACTIVE=demo` in Render Environment settings and set `SPRING_DATASOURCE_URL`, `DB_USER`, and `DB_PASSWORD`.

---

## Running Tests

```bash
mvn test
```
