# PocketLedger — Personal Finance Management System

A full-stack personal finance management application built with **Java 20**, **Spring Boot 3**, **PostgreSQL**, **React**, **TypeScript**, and **Tailwind CSS**.

---

## Overview

PocketLedger helps you take control of your money. Track income and expenses, organize transactions into custom categories, set monthly budgets with live utilization tracking, and visualize spending habits through rich analytics — all in one place.

---

## Features

- **Authentication & Security** — Register, login, logout, update profile, change password. BCrypt password hashing with stateless JWT authentication.
- **User Isolation** — Every user's data (categories, transactions, budgets) is fully isolated.
- **Transaction Management** — Full CRUD with search by description/category, filter by type/category/date range, sorting, and pagination.
- **Category Management** — 12 default categories seeded on registration, plus create/edit/delete custom categories with in-use protection.
- **Monthly Budgets** — Per-category spending limits with live `spentAmount`, `remainingAmount`, `utilizationPercentage`, and `SAFE` / `WARNING` / `EXCEEDED` status.
- **Dashboard & Analytics** — KPI cards and Recharts visualizations: Income vs Expense, Expense by Category, Monthly Spending Trend, Savings Trend, and Budget Utilization.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 20, Spring Boot 3.4.1, Spring Security, Spring Data JPA, Hibernate, JWT (jjwt 0.12.5), Lombok, Bean Validation, JUnit 5, Mockito |
| **Database** | PostgreSQL 19 |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, React Hook Form, Recharts, Lucide Icons |

---

## Architecture

```
React + TypeScript (Vite) ──▶ Axios (JWT) ──▶ Spring Boot REST Controllers
                                                        │
                                              Service Layer (@Transactional)
                                                        │
                                              Spring Data JPA Repositories
                                                        │
                                                   PostgreSQL 19
```

---

## Project Structure

```
PocketLedger/
├── backend/       # Spring Boot REST API & JUnit/Mockito tests
├── frontend/      # React + TypeScript + Tailwind SPA
├── postman/       # Postman collection for API testing
├── .env.example   # Root environment template
└── .gitignore
```

---

## Database

Four normalized tables:

- `users`
- `categories`
- `transactions`
- `budgets`

See [`backend/src/main/resources/schema-reference.sql`](backend/src/main/resources/schema-reference.sql) for the full schema, constraints, and indexes.

---

## API Endpoints

| Method | Endpoint |
|---|---|
| GET | `/api/health` |
| POST | `/api/auth/register` |
| POST | `/api/auth/login` |
| POST | `/api/auth/logout` |
| GET | `/api/auth/me` |
| PUT | `/api/auth/profile` |
| PUT | `/api/auth/password` |
| GET / POST | `/api/categories` |
| GET / PUT / DELETE | `/api/categories/{id}` |
| GET / POST | `/api/transactions` |
| GET / PUT / DELETE | `/api/transactions/{id}` |
| GET / POST | `/api/budgets` |
| GET / PUT / DELETE | `/api/budgets/{id}` |
| GET | `/api/analytics/summary` |
| GET | `/api/analytics/category-expenses` |
| GET | `/api/analytics/monthly` |
| GET | `/api/analytics/budget-status` |

Import [`postman/SpendWise.postman_collection.json`](postman/SpendWise.postman_collection.json) to test all endpoints.

---

## Getting Started

### Prerequisites

- Java 20+
- Maven 3.9+
- Node.js 18+
- PostgreSQL 19

### 1. Create the database

```sql
CREATE DATABASE spendwise;
```

### 2. Configure environment variables

Copy `backend/.env.example` to `backend/.env` and fill in:

```env
DATABASE_URL=jdbc:postgresql://localhost:5432/spendwise
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=your_password
JWT_SECRET=your-32-character-minimum-secret-key
JWT_EXPIRATION_MS=86400000
FRONTEND_URL=http://localhost:5173
SERVER_PORT=8080
APP_SEED_ENABLED=true
DEMO_USER_EMAIL=demo@gmail.com
DEMO_USER_PASSWORD=Pass@123
```

Copy `frontend/.env.example` to `frontend/.env`:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

### 3. Start the backend

```bash
cd backend
mvn spring-boot:run
```

### 4. Start the frontend

```bash
cd frontend
npm install
npm run dev
```

### 5. Open the app

Navigate to **http://localhost:5173**

Demo login:
- **Email:** `demo@gmail.com`
- **Password:** `Pass@123`

---

## Running Tests

```bash
cd backend
mvn test
```

---

## Future Improvements

- Flyway database migrations
- Recurring transactions scheduler
- CSV / PDF export
- Multi-currency support
- Mobile app (React Native)
