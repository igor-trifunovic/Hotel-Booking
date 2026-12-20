# Hotel Management System — Backend

Hotel Management System (HMS) is a hospitality software project designed for small and medium-sized hotels. It connects a public guest booking website with an internal hotel operations portal through a shared backend and database.

The project is developed incrementally as a professional software engineering portfolio and a foundation for a potential multi-tenant SaaS product.

## Product vision

| Area | Target workflows |
|---|---|
| Guest booking | Hotel discovery, availability by room type and occupancy, rate plans, offers, checkout, reservation management and online check-in |
| Front desk | Daily arrivals and departures, in-house guests, room calendar, reservations, check-in/check-out and guest folios |
| Housekeeping | Prioritized cleaning tasks, room readiness and maintenance reporting on mobile devices |
| Management | Seasonal pricing, promotions, occupancy and revenue reporting, staff administration and audit history |

## Architecture direction

The target architecture is a modular monolith with clear domain boundaries and hotel-scoped access. The guest website and staff portal share the same Spring Boot API and PostgreSQL database. The model will evolve toward multi-tenant isolation, with further infrastructure introduced as operational needs arise.

> Frontend: [Hotel-Management-System-Frontend](https://github.com/igor-trifunovic/Hotel-Management-System-Frontend)

## Implemented capabilities

- **Stateless JWT authentication** with BCrypt password hashing and USER/ADMIN roles
- **Staff operations** with hotel-scoped room inventory, active reservation listing, staff-created bookings and cancellation
- **Hotel search** across name and location for a date range, returning available
  room counts and the lowest nightly price per hotel
- **Availability check** per hotel that excludes overlapping reservations
- **Reservations** with automatic price calculation, ownership checks and soft cancellation
- **Password reset** by emailed single-use token, valid 30 minutes
- **Hotel images**: a cover image per hotel plus an ordered gallery
- **Autocomplete suggestions** for the search field
- Consistent JSON error responses mapped from typed exceptions

## Tech stack

| Layer | Choice |
|---|---|
| Language / runtime | Java 21 |
| Framework | Spring Boot 3.5.9 (Web, Data JPA, Security, Validation, Mail) |
| Database | PostgreSQL 14 with Flyway migrations |
| Auth | JJWT 0.12.6, BCrypt |
| Build | Maven (wrapper included) |

## API

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/forgot-password` | Public |
| POST | `/api/auth/reset-password` | Public |
| GET | `/api/search?query=&checkIn=&checkOut=` | Public |
| GET | `/api/availability?hotelId=&checkIn=&checkOut=` | Public |
| GET | `/api/hotels`, `/api/hotels/{id}`, `/api/hotels/suggestions` | Public |
| GET | `/api/rooms?hotelId=` | Public |
| POST | `/api/hotels`, `/api/rooms` | ADMIN |
| POST | `/api/reservations` | Authenticated |
| GET | `/api/reservations/me` | Authenticated |
| PUT/DELETE | `/api/reservations/{id}` | Owner |
| GET | `/api/reservations?hotelId=` | ADMIN |

## Getting started

Requirements: Java 21 and PostgreSQL 14. Docker is needed for integration tests.

1. Connect as your application role and create the database. The role must own the database or have permission to create objects in its schema.

   ```sql
   CREATE DATABASE hotelmanagementsystem;
   ```

2. Provide the configuration values, either as environment variables or in a
   gitignored `.env` file at the project root:

   ```properties
   DB_USERNAME=your_postgresql_role
   DB_PASSWORD=your_password
   JWT_SECRET=base64_encoded_256_bit_key
   MAIL_USERNAME=you@gmail.com
   MAIL_PASSWORD=google_app_password
   ```

3. Run it. Flyway applies the migrations on startup:

   ```bash
   ./mvnw spring-boot:run
   ```

The API is then available at `http://localhost:8080`.

`app.cors.allowed.origins` and `app.frontend.url` both point at
`http://localhost:3000`, the frontend's dev server. The reset-password email links
there, so run the frontend too if you want to exercise that flow end to end.

Registration always creates a USER. To get an admin, promote a row directly:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'you@example.com';
```

## Staff room inventory

Use a bearer token for an account assigned to the hotel. An operator can add a
membership by inserting the existing user and hotel IDs into the database:

```sql
INSERT INTO hotel_staff (user_id, hotel_id) VALUES (42, 7);
```

- `GET /api/staff/rooms?hotelId=7` lists the assigned hotel's rooms.
- `POST /api/staff/rooms` creates a room. Send `hotelId`, `roomNumber`, `roomType`
  and `price` in the JSON body.
- Requests for an unassigned hotel return HTTP 403. Duplicate room numbers
  within the assigned hotel return HTTP 409.

## Staff reservations

Use the bearer token of a staff member assigned to the hotel.

- `GET /api/staff/hotels/{hotelId}/reservations` returns the hotel's active reservations
  ordered by check-in date and ID, newest first. Use zero-based `page` and
  `size` to navigate the paginated response.

- `POST /api/staff/hotels/{hotelId}/reservations` creates a reservation for an
  existing guest account. Send `guestId`, `roomId`, `checkInDate` and
  `checkOutDate` in the JSON body. The room must belong to the hotel.
- `DELETE /api/staff/hotels/{hotelId}/reservations/{reservationId}` cancels a
  reservation for that hotel and returns HTTP 204.

Dates use ISO format and the checkout date is exclusive. An active overlap
returns HTTP 409. Cancellation makes the room available for the affected dates.

## Staff access rules

Staff endpoints require a valid bearer token and a current membership in
`hotel_staff` for the requested hotel. Membership grants reception access for
that hotel and is checked on every operation. A platform administrator also
needs a membership to use staff endpoints.

Staff requests without valid authentication return HTTP 401. Requests for an
unassigned hotel return HTTP 403. A room or reservation ID outside the requested
hotel returns HTTP 404. Removing a membership revokes staff access immediately.

## Database

Six migrations under `src/main/resources/db/migration` define the whole schema:
users, hotels, rooms, reservations, password-reset tokens, hotel images and hotel staff assignments.
`spring.jpa.hibernate.ddl-auto=none`, so Hibernate never alters tables.

Use a fresh PostgreSQL database for this migration set. Import existing MySQL
data separately if it needs to be retained.

## Tests

With Docker running, execute the full test suite from the repository root:

```powershell
.\mvnw.cmd verify
```

The integration tests start PostgreSQL with Testcontainers and run the Flyway
migrations before exercising reservation concurrency and the reservation API.

## Development roadmap

- Guest-first booking experience, occupancy-aware room types, rates and offers
- Front desk lifecycle: arrivals, departures, room assignment and stay status
- Housekeeping and room readiness workflows
- Folios, payments, financial reporting and audit history
- Multi-tenant SaaS evolution, observability and deployment automation
