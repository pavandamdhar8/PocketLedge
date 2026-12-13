# SpendWise — Personal Finance Management System

A full-stack personal finance management application built with **Java 21**, **Spring Boot 3**, **PostgreSQL**, **React**, **TypeScript**, and **Tailwind CSS**.

## Screenshots

> _Add application screenshots after running locally:_
> - `docs/screenshots/dashboard.png` — Financial Dashboard & Charts
> - `docs/screenshots/transactions.png` — Searchable & Filterable Transactions
> - `docs/screenshots/budgets.png` — Monthly Budget Utilization Progress
> - `docs/screenshots/analytics.png` — Yearly Analytics & Category Breakdown

## Overview

SpendWise helps individuals track income and expenses, organize transactions into customizable categories, enforce monthly category budgets with live utilization thresholds (`SAFE`, `WARNING`, `EXCEEDED`), and analyze spending habits through backend-computed analytics.

## Features

- **Authentication & Security**: Registration, login, logout, profile updates, password changes, BCrypt hashing, and stateless JWT authentication.
- **Strict User Isolation**: Users can only read, modify, or delete their own categories, transactions, and budgets.
- **Transaction Management**: Full CRUD, search by description/category, filter by type/category/date range, sorting, and pagination.
- **Category Management**: 12 starter categories seeded per user on registration, plus custom category CRUD with in-use deletion protection.
- **Monthly Budgets**: Per-category monthly spending limits with live `spentAmount`, `remainingAmount`, `utilizationPercentage`, and `SAFE` / `WARNING` / `EXCEEDED` indicators.
- **Dashboard & Analytics**: Server-side KPIs and Recharts visualizations (Income vs Expense, Expense by Category, Monthly Spending Trend, Savings Trend, Budget Utilization).

## Architecture

```text
React + TypeScript (Vite) ──▶ Axios (JWT) ──▶ Spring Boot REST Controllers
                                                      │
                                            Service Layer (@Transactional)
                                                      │
                                            Spring Data JPA Repositories
                                                      │
                                               PostgreSQL 18
```

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4.1, Spring Web, Spring Data JPA, Hibernate, Spring Security, JWT (`jjwt` 0.12.5), Bean Validation, Lombok, JUnit 5, Mockito
- **Database**: PostgreSQL 18
- **Frontend**: React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, React Hook Form, Recharts, Lucide Icons

## Project Structure

```text
SpendWise/
├── backend/       # Spring Boot 3 REST API & JUnit/Mockito tests
├── frontend/      # React + TypeScript + Tailwind SPA
├── docs/          # Comprehensive documentation & interview prep guide
├── postman/       # Postman collection for API testing
├── .env.example   # Root environment template
└── .gitignore
```

## Database

Four normalized PostgreSQL tables:
- `users`
- `categories`
- `transactions`
- `budgets`

See [`backend/src/main/resources/schema-reference.sql`](backend/src/main/resources/schema-reference.sql) and [`docs/PROJECT_DOCUMENTATION.md`](docs/PROJECT_DOCUMENTATION.md) for full ER diagrams, constraints, and indexes.

## API Endpoints

- `GET /api/health`
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `PUT /api/auth/profile`, `PUT /api/auth/password`
- `GET/POST /api/categories`, `GET/PUT/DELETE /api/categories/{id}`
- `GET/POST /api/transactions`, `GET/PUT/DELETE /api/transactions/{id}`
- `GET/POST /api/budgets`, `GET/PUT/DELETE /api/budgets/{id}`
- `GET /api/analytics/summary`, `/category-expenses`, `/monthly`, `/budget-status`

Import [`postman/SpendWise.postman_collection.json`](postman/SpendWise.postman_collection.json) to test all endpoints.

## Environment Variables

Copy `backend/.env.example` to `backend/.env` and `frontend/.env.example` to `frontend/.env`.

Required backend variables:
- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `JWT_SECRET` (at least 32 characters)
- `FRONTEND_URL`

## Running Locally

1. Create PostgreSQL database:
   ```sql
   CREATE DATABASE spendwise;
   ```
2. Configure `backend/.env` and `frontend/.env`.
3. Start the backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
4. Start the frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
5. Open `http://localhost:5173`.

## Testing

```bash
cd backend
mvn test
```

## Documentation

- [`docs/PROJECT_DOCUMENTATION.md`](docs/PROJECT_DOCUMENTATION.md) — Complete architecture, database, API, Java/Spring/SQL concepts, and 40+ interview Q&As.
- [`docs/INTERVIEW_PREPARATION.md`](docs/INTERVIEW_PREPARATION.md) — Placement interview cheat sheet (120+ targeted questions & answers).

## Future Improvements

- Flyway database migrations
- Recurring transactions scheduler
- CSV/PDF report exports
- Multi-currency support
