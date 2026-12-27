# Book My Event

An event booking application: Spring Boot microservices with a React frontend.

## Architecture

| Component | Port | Description |
|---|---|---|
| `user-service` | 8081 | Registration, login, user profiles |
| `event-service` | 8082 | Events, venues, artists, image uploads |
| `booking-service` | 8083 | Bookings; calls `event-service` and `payment-service` |
| `payment-service` | 8084 | Razorpay orders and payments |
| `notification-service` | – | Empty stub, not part of the Docker setup |
| `frontend` | 5173 | React app, see [frontend/README.md](frontend/README.md) |
| PostgreSQL | 5432 | Databases `user_db` and `event_db` |
| MinIO | 9000, 9001 | File storage (S3 API and web console) |

**Stack:** Java 17, Spring Boot 4.0.6, PostgreSQL 16, JWT authentication, OpenFeign, MinIO, React 19, TypeScript, Vite, Tailwind CSS v4.

## Getting started

### Prerequisites

- Docker with Docker Compose
- Node.js 20.19+ or 22.12+ (for the frontend)
- Java 17 (only to build a service outside Docker)

### 1. Set the Razorpay keys

`payment-service` needs `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET`, which `docker-compose.yml` does not set. Use test-mode keys and put them in a `docker-compose.override.yml` next to it, which Compose reads automatically:

```yaml
services:
  payment-service:
    environment:
      RAZORPAY_KEY_ID: <your test key id>
      RAZORPAY_KEY_SECRET: <your test key secret>
```

The file holds secrets, so it is git-ignored.

### 2. Start the backend

```bash
docker compose up -d --build
```

This starts PostgreSQL, MinIO and the four services. The one-off `minio-init` container creates the storage buckets and a user per service. After changing a file in `minio/policies/`, apply it with:

```bash
docker compose up --no-deps minio-init
```

### 3. Start the frontend

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173.

### Creating an admin

New accounts get the `ROLE_USER` role. To make one an admin, update it in the database and log in again:

```bash
docker exec postgres psql -U postgres -d user_db \
  -c "UPDATE users SET role = 'ROLE_ADMIN' WHERE email = 'you@example.com';"
```

## API conventions

- Admin operations live under `/admin/**` (`/api/admin/**` in `user-service`) and require the admin role.
- Uploaded files go from the browser straight to MinIO through a presigned URL. The database stores only the object key.

## Building a service

```bash
cd event-service
./mvnw -q -DskipTests package
```
