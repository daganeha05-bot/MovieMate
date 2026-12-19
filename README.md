# MovieMate — Full-Stack Movie Ticket Booking Platform

> **Your Movies. Your Moments.**

MovieMate is a complete, commercial-style full-stack movie ticket booking web application built with **HTML5, CSS3, Vanilla JavaScript**, **Java / Spring Boot 4**, **Spring Security**, **Spring Data JPA**, and **MySQL 8**.

All payments are **clearly-labeled DEMO simulations** — no real payment gateway or real card credentials are used.

---

## Key Features

- **Premium Dark Cinema UI**: Deep navy/obsidian surfaces, crimson accents with subtle violet highlights, smooth micro-animations, responsive layout across desktop, tablet, and mobile.
- **Authentication & RBAC**: Register, login, logout, BCrypt password hashing, self-contained HS256 JWT stored in an `HttpOnly`, `SameSite=Lax` cookie (also accepts `Authorization: Bearer <token>`), and role-based access control (`ROLE_USER` / `ROLE_ADMIN`).
- **Movie Discovery**: Featured hero carousel, Trending, Now Showing, Coming Soon, live search, genre pills, and language filters.
- **Movie Details & Showtimes**: Poster/banner, cast, director, certification, duration, rating, trailer modal, city selector, date strip, and theatres grouped with showtimes.
- **Interactive Seat Booking**: Visual cinema seating layout with **Regular**, **Premium**, and **Recliner** tiers, live price calculation, seat limits, and booked-seat blocking.
- **Double-Booking Prevention (Concurrency Safe)**:
  1. `PESSIMISTIC_WRITE` row lock on the `Show` record inside `@Transactional` checkout.
  2. MySQL composite unique index `uk_booking_seats_active_lock (show_id, seat_id, active_lock)` where `active_lock = 1` for confirmed bookings and `NULL` for cancelled/failed records.
- **Simulated DEMO Payment System**: UPI, Card, and Net Banking options with processing animation, selectable Success / Failure outcomes, retry support on failure, and zero storage of real card numbers or CVV.
- **Booking Confirmation & Printable Ticket**: Unique `MM-YYYYMMDD-XXXXXX` booking ID, offline-capable SVG QR code, full fare breakdown, and `@media print` ticket layout.
- **My Bookings Dashboard**: Upcoming, Previous, and All booking filters, ticket viewer, retry button for failed payments, and configurable cancellation cutoff (default: 2 hours before showtime) that immediately releases seats.
- **Admin Dashboard (`ROLE_ADMIN`)**: KPI statistics, top movies by revenue, full movie CRUD, theatre/screen management (auto-generates Regular/Premium/Recliner seat layouts), showtime scheduling, seat category price updates, and full booking table.

---

## Project Folder Structure

```text
moviemate/
├── .env.example                    # Environment variable template (never commit .env!)
├── .gitignore
├── README.md
├── database/
│   ├── schema.sql                  # Normalized 10-table MySQL schema with FKs & indexes
│   └── seed.sql                    # Optional manual SQL bootstrap
├── backend/
│   ├── pom.xml                     # Spring Boot 4.2.0, WebMVC, Data JPA, Security, Validation, MySQL
│   └── src/
│       ├── main/
│       │   ├── java/com/moviemate/
│       │   │   ├── MovieMateApplication.java
│       │   │   ├── config/         # SecurityConfig, JwtService, JwtAuthFilter, WebConfig, DataInitializer
│       │   │   ├── controller/     # Auth, Movie, Theatre, Show, Booking, Admin, Health
│       │   │   ├── dto/            # Validated Java record request/response DTOs
│       │   │   ├── entity/         # 10 JPA entities + enums/
│       │   │   ├── exception/      # GlobalExceptionHandler + custom exceptions
│       │   │   ├── repository/     # Spring Data JPA repositories & pessimistic locks
│       │   │   └── service/        # Business logic & transactional booking engine
│       │   └── resources/
│       │       └── application.properties
│       └── test/java/com/moviemate/ # Unit & booking logic tests
└── frontend/
    ├── index.html                  # Homepage (hero, trending, now showing, coming soon, search)
    ├── movie.html                  # Movie details, trailer modal, city/date/theatre/showtimes
    ├── seats.html                  # Interactive seat grid & DEMO payment modal
    ├── ticket.html                 # Confirmation ticket with QR code & print button
    ├── bookings.html               # My Bookings dashboard
    ├── auth.html                   # Sign in & registration
    ├── admin.html                  # Role-protected Admin Dashboard
    ├── css/                        # styles.css, seats.css, ticket.css, admin.css
    ├── js/                         # api.js, ui.js, qrcode.js, home.js, movie.js, seats.js, ticket.js, bookings.js, auth.js, admin.js
    └── assets/posters/             # 16 bespoke SVG cinema posters & hero banners
```

---

## Database Setup (MySQL 8.0+)

1. Ensure MySQL Server 8.0 is running (`MySQL80` service).
2. Create the database (optional — Spring Boot also uses `createDatabaseIfNotExist=true` and Hibernate `ddl-auto=update`):
   ```powershell
   & "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\schema.sql
   ```
3. Copy `.env.example` to `.env` for reference and set your environment variables before starting the backend (never commit passwords to Git).

---

## How to Run Locally

### Option 1: One-Step PowerShell Launcher (Recommended)

Run from the workspace root — it uses the direct JDK path, prompts for your existing MySQL `root` password securely (hidden input, never saved), creates only the `moviemate` database if missing (never touches `ExpenseIQ` or any other database), and starts Spring Boot serving both the API and frontend on `http://localhost:8080`:

```powershell
cd c:\Users\dagav\Downloads\moviemate
powershell -ExecutionPolicy Bypass -File .\start-moviemate.ps1
```

### Option 2: Manual Environment Variables

In PowerShell:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace-with-a-random-secret-key-at-least-32-characters"

cd backend
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

*(Optional) If you prefer serving `frontend/` separately on port 5500 (e.g., VS Code Live Server), CORS is already configured for `http://localhost:5500` and `api.js` automatically targets `http://localhost:8080/api`.*

### Seeded Demo Accounts (created on first startup)

| Role | Email | Password |
| :--- | :--- | :--- |
| Standard User | `user@moviemate.local` | `User@123` |
| Administrator | `admin@moviemate.local` | `Admin@123` |

Override these anytime using `ADMIN_SEED_EMAIL`, `ADMIN_SEED_PASSWORD`, `DEMO_USER_SEED_EMAIL`, and `DEMO_USER_SEED_PASSWORD`.

---

## REST API Overview

| Method | Endpoint | Access | Purpose |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Health check |
| `POST` | `/api/auth/register` | Public | Register a new user (`ROLE_USER`) |
| `POST` | `/api/auth/login` | Public | Authenticate & issue HttpOnly JWT cookie |
| `POST` | `/api/auth/logout` | Public | Clear auth cookie |
| `GET` | `/api/auth/me` | Auth | Current user profile & roles |
| `GET` | `/api/movies` | Public | Search/filter movies (`status`, `genre`, `language`, `q`) |
| `GET` | `/api/movies/trending` | Public | Trending movies |
| `GET` | `/api/movies/featured` | Public | Featured hero banner movies |
| `GET` | `/api/movies/filters` | Public | Distinct genres, languages, cities |
| `GET` | `/api/movies/{id}` | Public | Movie details |
| `GET` | `/api/movies/{id}/shows` | Public | Upcoming shows grouped by theatre (`city`, `date`) |
| `GET` | `/api/theatres` | Public | List theatres (optional `city`) |
| `GET` | `/api/shows/{showId}/seats` | Public | Full seat layout with real-time `booked` flags |
| `POST` | `/api/bookings/checkout` | Auth | Transactional booking + simulated payment |
| `GET` | `/api/bookings/my` | Auth | Current user's booking history |
| `GET` | `/api/bookings/{ref}` | Auth (Owner/Admin) | Booking & QR ticket details |
| `POST` | `/api/bookings/{ref}/cancel` | Auth (Owner/Admin) | Cancel booking & release seat locks |
| `GET` | `/api/admin/stats` | Admin | KPI summary & top movies by revenue |
| `GET/POST/PUT/DELETE` | `/api/admin/movies[/{id}]` | Admin | Manage movies |
| `GET/POST/DELETE` | `/api/admin/theatres[/{id}]` | Admin | Manage theatres |
| `GET/POST` | `/api/admin/screens` | Admin | Manage screens & auto-generate seat grids |
| `GET/POST/PATCH/DELETE` | `/api/admin/shows[/{id}][/prices]` | Admin | Manage showtimes & seat category pricing |
| `GET` | `/api/admin/bookings` | Admin | View all customer bookings |

---

## Testing

Run backend unit tests:
```powershell
cd backend
mvn test
```

*(Note: If the default Oracle `java.exe` shim on Windows hangs, prepend `C:\Program Files\Java\jdk-26.0.2.1\bin` to your `PATH` or set `$env:JAVA_HOME="C:\Program Files\Java\jdk-26.0.2.1"`.)*
