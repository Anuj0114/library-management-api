# Library Management REST API

A Spring Boot REST API for a small library: manage books and members, borrow and return books, and track overdue loans and late fines.

## Screenshots
| Books | Borrowing |
|---|---|
| ![Books page](docs/screenshots/books.png) | ![Borrow a book](docs/screenshots/borrow.png) |
| **Business rule error** | **Swagger API docs** |
| ![No copies error](docs/screenshots/error.png) | ![Swagger UI](docs/screenshots/swagger.png) |

## Tech stack
Java 17 · Spring Boot 3.5 · Spring Web · Spring Data JPA (Hibernate) · H2 / MySQL · Bean Validation · springdoc OpenAPI (Swagger UI) · JUnit 5 · Mockito · MockMvc · Maven

## Features
- CRUD for books and members, with search and pagination (`GET /api/books?search=java&page=0&size=10`)
- Borrow and return books with business rules:
  - a copy must be available
  - max 3 active loans per member (configurable)
  - no two copies of the same book per member
  - 14-day loan period, ₹10 per day late fine (configurable)
- Overdue loan report and per-member loan history
- Input validation with clear field-level error messages
- Global exception handling with consistent JSON errors (400 / 404 / 409 / 500)
- Simple web front end (HTML/CSS/JavaScript with `fetch`) for books, members and loans
- 25 automated tests: unit, Mockito service tests, and MockMvc integration tests

## Architecture
```
Controller  ->  Service  ->  Repository  ->  Database
   (DTOs, @Valid)   (rules, @Transactional)   (Spring Data JPA)
                 \-> GlobalExceptionHandler (error JSON)
```

## Run it
```bash
mvn test               # run all 25 tests
mvn spring-boot:run    # start on http://localhost:8080
```
- Web page: http://localhost:8080 (plain HTML, CSS and JavaScript in `src/main/resources/static`)
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:librarydb`, user `sa`, no password)

Sample books and members are loaded on startup.

### Use MySQL
Create a database `librarydb`, set your credentials in `src/main/resources/application-mysql.properties`, then:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## API
| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/books` | Add a book |
| GET | `/api/books` | List / search books (paged) |
| GET, PUT, DELETE | `/api/books/{id}` | Get, update, delete a book |
| POST | `/api/members` | Add a member |
| GET | `/api/members` | List members |
| GET, PUT, DELETE | `/api/members/{id}` | Get, update, delete a member |
| GET | `/api/members/{id}/loans` | Loan history of a member |
| POST | `/api/loans/borrow` | Borrow a book `{ "memberId": 1, "bookId": 3 }` |
| POST | `/api/loans/{loanId}/return` | Return a book (fine calculated) |
| GET | `/api/loans/overdue` | All overdue loans |
