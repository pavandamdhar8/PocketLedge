# SpendWise Backend (Spring Boot 3 + Java 21)

REST API server for SpendWise Personal Finance Management System.

## Tech Stack
- Java 21, Spring Boot 3.4.1
- Spring Web, Spring Data JPA (Hibernate), Spring Security, Bean Validation
- PostgreSQL 18
- JWT (`jjwt` 0.12.5) + BCrypt password hashing
- JUnit 5, Mockito, Spring MockMvc

## Configuration
Copy `.env.example` to `.env` inside `backend/` and configure:
- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `JWT_SECRET` (minimum 32 characters)
- `FRONTEND_URL`
- `APP_SEED_ENABLED` / `DEMO_USER_EMAIL` / `DEMO_USER_PASSWORD` (development only)

## Run & Test
```bash
mvn test
mvn spring-boot:run
```
API base URL: `http://localhost:8080/api`
