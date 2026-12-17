# CampusConnect – Smart Student Placement & Recruitment Management System

## Overview
CampusConnect is a full-stack placement and recruitment portal built with **Java 21 + Spring Boot 4**, **MySQL**, and **HTML5/CSS3/Bootstrap 5/JavaScript**. It connects students, verified companies/recruiters, and placement administrators with smart eligibility matching, readiness scoring, OTP-verified onboarding, interview scheduling, and moderation workflows.

## Tech Stack
| Layer | Technology |
|---|---|
| Frontend | HTML5, CSS3, JavaScript (ES6+), Bootstrap 5.3, Font Awesome 6, Chart.js |
| Backend | Java 21, Spring Boot 4.0.9, Spring Web MVC, Spring Security, JWT (`jjwt 0.12.6`) |
| Persistence | Spring Data JPA, Hibernate, MySQL 8+ (H2 in-memory for tests) |
| Email | Spring Boot Mail + Brevo SMTP (with console dev fallback) |
| Build & Testing | Maven, JUnit 5, Mockito, MockMvc |
| Deployment | Railway (Backend + MySQL), Vercel (Frontend) |

## Prerequisites
- Java 21 (OpenJDK / Eclipse Temurin)
- MySQL Server 8+
- Maven 3.8+ (or VS Code Extension Pack for Java / Spring Boot Extension Pack)
- VS Code Live Server extension (for frontend)

## MySQL Setup
1. Start the MySQL Windows service (e.g., `net start MySQL80` or via `services.msc`).
2. Connect as `root` and create the database and user:
   ```sql
   CREATE DATABASE IF NOT EXISTS campusconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER IF NOT EXISTS 'campusconnect_user'@'localhost' IDENTIFIED BY 'YourStrongPassword123!';
   GRANT ALL PRIVILEGES ON campusconnect.* TO 'campusconnect_user'@'localhost';
   FLUSH PRIVILEGES;
   ```
3. In `dev` profile, Hibernate (`ddl-auto: update`) creates/updates tables automatically. For production or manual initialization, see `database/schema.sql`.

## Environment Variables
Copy `.env.example` to `.env` (never commit `.env`) and configure:
- `DB_URL` (default in dev: `jdbc:mysql://localhost:3306/campusconnect?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (at least 64 characters in production)
- `BREVO_SMTP_HOST`, `BREVO_SMTP_PORT`, `BREVO_SMTP_USER`, `BREVO_SMTP_PASSWORD`
- `MAIL_DEV_FALLBACK=false` (default; email delivery is disabled if SMTP credentials are missing)
- `CORS_ALLOWED_ORIGINS` (default includes `http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000`)
- `APP_SEED_DEMO_DATA=false` (default; optional demo seeding is dev-profile-only and requires unique `DEMO_ADMIN_PASSWORD`, `DEMO_STUDENT_PASSWORD`, `DEMO_TECHNOVA_PASSWORD`, and `DEMO_FINPULSE_PASSWORD` values)

## Running Locally (VS Code)

### Backend
```powershell
cd backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```
API runs at `http://localhost:8080`. Health check: `GET http://localhost:8080/api/health`.

### Frontend
1. Open the `frontend/` folder in VS Code.
2. Right-click `index.html` → **Open with Live Server** (runs at `http://127.0.0.1:5500` or `http://localhost:5500`).

## Key API Endpoints
- **Auth:** `POST /api/auth/register/student`, `POST /api/auth/register/company`, `POST /api/auth/verify-otp`, `POST /api/auth/resend-otp`, `POST /api/auth/login`, `GET /api/auth/me`
- **Student:** `GET/PUT /api/student/profile`, `POST /api/student/profile/photo`, `POST/DELETE /api/student/skills`, `POST/DELETE /api/student/certificates`, `POST/DELETE /api/student/resumes`, `GET/POST /api/student/bookmarks/{jobId}`, `GET/POST /api/student/follow/{companyId}`, `GET /api/student/interviews`
- **Jobs & Applications:** `GET /api/jobs`, `GET /api/jobs/{jobId}`, `POST /api/jobs/{jobId}/apply`, `GET /api/applications/my`, `PATCH /api/applications/{id}/decline`
- **Company:** `GET/PUT /api/company/profile`, `POST /api/company/profile/logo`, `GET/POST/PUT /api/company/jobs`, `GET /api/company/applicants`, `PATCH /api/company/applications/{id}/status`, `GET/POST /api/company/interviews`
- **Admin:** `GET /api/admin/analytics`, `GET /api/admin/users`, `PATCH /api/admin/users/{id}/toggle-active`, `GET /api/admin/companies`, `PATCH /api/admin/companies/{id}/verify`, `GET /api/admin/jobs`, `PATCH /api/admin/jobs/{id}/moderate`, `DELETE /api/admin/jobs/{id}`, `GET /api/admin/applications`, `GET /api/admin/feedback`, `PATCH /api/admin/feedback/{id}/respond`
- **Files, Notifications, Feedback:** `/api/files/**`, `/api/notifications/**`, `/api/feedback/**`, `/api/health`

## Testing
```powershell
cd backend
mvn test
```

## Deployment
- **Backend + MySQL on Railway:** Deploy `backend/` using `backend/Dockerfile` + `backend/railway.json`, attach a Railway MySQL database, set `SPRING_PROFILES_ACTIVE=prod` and all production env vars (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `BREVO_SMTP_USER`, `BREVO_SMTP_PASSWORD`, `CORS_ALLOWED_ORIGINS`). Use a TLS-enabled database URL and explicit frontend origins; production demo seeding is rejected.
- **Frontend on Vercel:** Deploy `frontend/` (`frontend/vercel.json` runs `node build-config.js` to inject `API_BASE_URL` into `assets/js/env.js`). Set `API_BASE_URL` to your HTTPS Railway backend URL in Vercel project settings.
