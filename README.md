# GymFlow: Gym Management System

A full-stack gym management web app built with **Spring Boot 3**, **Thymeleaf** and **Bootstrap 5**.
Front-desk staff register members, sell membership plans, **record payments received at the desk**,
check members in and out, and see the state of the business on a dashboard.

> **Payments:** GymFlow does not process card or online payments. Members pay at the gym
> (cash, card terminal, bank transfer...), and staff record each payment so the system always
> knows what has been paid and what is still owed.

---

## Features

| Area | What it does |
|---|---|
| **Dashboard** | Members with an active plan, today's check-ins, who is in the gym now, money collected this month, outstanding balances, plans expiring in the next 7 days, 6-month revenue chart |
| **Members** | Register, edit, search (name / code / phone / email), filter by status, paginated list, auto-generated member codes (`GF-00001`), assign a personal trainer, full profile with plan, payment and visit history |
| **Membership plans** | Create plans with duration and price, discounted fees per member, renewals that start the day after the current plan ends, cancel subscriptions, active / expired / upcoming status |
| **Payment records** | Record full or partial payments against a plan (or general payments), method (cash, card, bank transfer, online, other), reference numbers, overpayment protection, balance tracking (Paid / Partial / Unpaid), printable receipts, date-range and method filters with totals |
| **Check-in desk** | Check in by member code or phone (works with barcode scanners), blocks members without an active plan, check out, visit duration, history by day |
| **Trainers** | Manage trainers and see how many members each one has |
| **Staff accounts** | Role-based access: **Admin** (manages plans, trainers, staff, can delete records), **Staff** (front desk) and **Viewer** (read-only, ideal for a public demo login). Enable/disable accounts, reset passwords, change your own password |

## Tech stack

- Java 17+, Spring Boot 3.5 (Web MVC, Data JPA, Security, Validation, Actuator)
- Thymeleaf + Bootstrap 5 + Chart.js (server-rendered, no separate frontend build)
- Spring Session JDBC (sessions stored in the database, so it runs on serverless hosts)
- H2 (local, zero setup) · PostgreSQL or MySQL (production)
- JUnit 5, MockMvc, Spring Security Test
- Docker, docker-compose, GitHub Actions CI, Vercel-ready

## Screenshots

_Add your screenshots to `docs/screenshots/` and link them here (dashboard, members list,
member profile, record payment, check-in desk, receipt)._

---

## Run locally (no database needed)

Requirements: **Java 17 or newer** and **Maven** (or open the folder in IntelliJ IDEA / VS Code / Eclipse).

```bash
mvn spring-boot:run
```

Open <http://localhost:8080> and sign in:

| Role | Username | Password | Can do |
|---|---|---|---|
| Admin | `admin` | `admin123` | Everything |
| Front desk | `staff` | `staff123` | Members, plans, payments, check-ins (no deleting) |
| Viewer | `demo` | `demo123` | Look at every page, change nothing (for public demos) |

Demo data (plans, trainers, 18 members, payments and visits) is created on first start.
Data is kept in `./data/` (H2 file database). Delete that folder to start fresh.

Run the tests:

```bash
mvn test
```

## Run with Docker + PostgreSQL

```bash
docker compose up --build
```

Then open <http://localhost:8080>.

---

## Deploy free on Vercel

Vercel runs this app with its **Container Runtime** (it builds the root `Dockerfile`).
It needs an external database because containers are stateless. Neon Postgres has a free tier
and connects to Vercel in a few clicks.

1. **Push this project to GitHub.**
2. In Vercel, go to **Add New → Project**, import the repository and click **Deploy**.
   Vercel detects the `Dockerfile` and selects the *Container* preset.
   If it picks something else, set **Framework Preset → Container** in the project settings
   (or run `vercel project update --framework container --yes`).
3. Open the project's **Storage** tab, create a **Neon (Postgres)** database on the free plan and
   connect it to the project. This adds `DATABASE_URL` (and related) variables automatically.
   GymFlow reads them; no manual JDBC URL is needed.
4. In **Settings → Environment Variables**, add:

   | Variable | Example | Notes |
   |---|---|---|
   | `ADMIN_PASSWORD` | a strong password | Password for the first `admin` account |
   | `SEED_DEMO_DATA` | `true` | Fills the app with demo data for a portfolio demo. Use `false` for a real gym |
   | `TZ` | `Asia/Colombo` | Time zone used for "today", check-ins and reports |
   | `GYM_NAME` | `Iron Temple Gym` | Shown in the sidebar, login page and receipts |
   | `GYM_CURRENCY` | `$`, `LKR`, `EUR` | Currency shown in the UI |

5. **Redeploy** (Deployments → ⋯ → Redeploy) so the variables are applied.

Notes:
- Containers sleep after a few minutes without traffic. The first request after that takes
  about 10–20 seconds while Java starts, then pages are fast.
- Vercel's Container Runtime is currently in beta, and the free Hobby plan is meant for personal,
  non-commercial use. That is fine for a portfolio demo; a real gym should use a paid plan or another host.
- The same `Dockerfile` also works on Render, Railway, Fly.io, Google Cloud Run or any VPS.

## Configuration reference

| Property / env var | Default | Description |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` in Docker | Use `prod` for an external database |
| `DB_URL` | - | JDBC URL, e.g. `jdbc:postgresql://host/db?sslmode=require` or `jdbc:mysql://host:3306/db` |
| `DB_USERNAME` / `DB_PASSWORD` | - | Database credentials (not needed when `DATABASE_URL` is set) |
| `DATABASE_URL` | - | `postgres://user:pass@host/db` style URL (Vercel/Neon, Render, Railway, Heroku) |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin` / `change-me-now` | First admin account, created only when there are no users |
| `SEED_DEMO_DATA` | `false` in prod | Create demo data on an empty database |
| `GYM_NAME`, `GYM_CURRENCY`, `TZ` | | Branding, currency and time zone |
| `PORT` | `8080` local, `80` in Docker | HTTP port |

## Project structure

```
src/main/java/com/gymflow
├── config/        Security, demo data seeder, DATABASE_URL support
├── model/         JPA entities: Member, MembershipPlan, Subscription, Payment, Attendance, Trainer, AppUser
├── repository/    Spring Data JPA repositories and queries
├── service/       Business rules (balances, renewals, check-in rules, dashboard metrics)
└── web/           MVC controllers, form objects, formatting helpers
src/main/resources
├── templates/     Thymeleaf pages (layout fragments, members, payments, attendance...)
└── static/        CSS, JS, favicon
src/test/java      Unit tests, service tests and page-rendering tests
```

## Business rules

- A plan's end date is calculated from its duration (a 1-month plan starting 1 March ends 31 March).
- A subscription's balance is its agreed fee minus the payments recorded against it. A payment
  can't exceed the remaining balance, and payment dates can't be in the future.
- Members can check in only if they are active, have a plan covering today, and aren't already checked in.
- Plans in use can't be deleted (stop offering them instead). Deleting a trainer unassigns their members.
- Only admins can delete members or payment records, and manage plans, trainers and staff accounts.
