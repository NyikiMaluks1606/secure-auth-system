# SecureAuthSystem

**A secure REST API for authentication, authorization and user management, built with Java and Spring Boot.**

SecureAuthSystem is a backend application designed to provide secure user authentication, account verification, token management and role-based access control. It uses Spring Security and JSON Web Tokens (JWT) to protect resources and manage authenticated sessions.

The project focuses on building a structured, maintainable and testable authentication backend using modern Java and Spring Boot technologies.

## Features

### Authentication and Account Management

- User registration with input validation.
- Secure password hashing using BCrypt.
- Duplicate email detection.
- Email verification using verification tokens.
- Login with email and password.
- Generic authentication error messages to reduce email enumeration.

### JWT Authentication

- JWT access-token generation and validation.
- JWT-based authentication through a custom authentication filter.
- Expired, malformed and invalid-signature token handling.
- Configurable access-token expiration.
- Protected REST API endpoints.

### Refresh Token Management

- Refresh-token generation and persistence.
- Refresh-token validation.
- Expiration detection and handling.
- Refresh-token revocation during logout.
- Removal of expired refresh tokens.

### Role-Based Authorization

- USER and ADMIN roles.
- Method-level authorization using `@PreAuthorize`.
- Protected user profile endpoint.
- Admin-only dashboard.
- Administrative user management.

### Administrative User Management

Administrators can:

- Retrieve all registered users.
- View an individual user.
- Update a user's role.
- Delete users.
- Remove associated refresh and verification tokens when deleting a user.

### Exception Handling and API Validation

- Centralized exception handling.
- Consistent error response structure.
- Appropriate HTTP status codes for common failures.
- Request validation using Jakarta Bean Validation.
- Handling for authentication, authorization, missing resources, invalid tokens and malformed request bodies.

### API Documentation

- OpenAPI documentation.
- Swagger UI for exploring and testing REST endpoints.

## Technology Stack

| Technology        | Purpose                          |
| ----------------- | -------------------------------- |
| Java 21           | Programming language             |
| Spring Boot       | Backend application framework    |
| Spring Security   | Authentication and authorization |
| Spring Data JPA   | Database persistence             |
| Hibernate         | ORM                              |
| MySQL 9           | Relational database              |
| JWT               | Stateless authentication         |
| BCrypt            | Password hashing                 |
| Spring Mail       | Email verification               |
| Maven             | Dependency and build management  |
| JUnit 5           | Automated testing                |
| Mockito           | Unit testing and mocking         |
| MockMvc           | Controller testing               |
| Swagger / OpenAPI | API documentation                |

## Application Architecture

The application follows a layered backend architecture:

- **Controller Layer:** Handles HTTP requests and API responses.
- **Service Layer:** Contains application logic and business rules.
- **Repository Layer:** Handles database operations through Spring Data JPA.
- **Entity Layer:** Represents persistent database entities.
- **DTO Layer:** Defines request and response data structures.
- **Security Layer:** Handles authentication, JWT processing and access control.
- **Exception Layer:** Centralizes application error handling.

## API Endpoints

Base URL:

`http://localhost:8081`

### Authentication

| Method | Endpoint             | Description                 |
| ------ | -------------------- | --------------------------- |
| POST   | `/api/auth/register` | Register a new user         |
| GET    | `/api/auth/verify`   | Verify an email address     |
| POST   | `/api/auth/login`    | Authenticate a user         |
| POST   | `/api/auth/refresh`  | Generate a new access token |
| POST   | `/api/auth/logout`   | Revoke a refresh token      |

### User

| Method | Endpoint            | Access       |
| ------ | ------------------- | ------------ |
| GET    | `/api/user/profile` | USER / ADMIN |

### Administration

| Method | Endpoint                     | Access |
| ------ | ---------------------------- | ------ |
| GET    | `/api/admin/dashboard`       | ADMIN  |
| GET    | `/api/admin/users`           | ADMIN  |
| GET    | `/api/admin/users/{id}`      | ADMIN  |
| PUT    | `/api/admin/users/{id}/role` | ADMIN  |
| DELETE | `/api/admin/users/{id}`      | ADMIN  |

### Application Health

| Method | Endpoint  | Description              |
| ------ | --------- | ------------------------ |
| GET    | `/`       | API availability         |
| GET    | `/health` | Application health check |

## Running the Project Locally

### Prerequisites

Make sure you have:

- Java 21 or later.
- MySQL 9.
- Git.
- Maven (or use the included Maven Wrapper).

### 1. Clone the repository

Clone the repository and navigate to the backend project directory.

### 2. Create the database

Create a MySQL database:

```sql
CREATE DATABASE secure_auth_db;
```

### 3. Configure environment variables

The application uses environment variables for sensitive configuration.

Configure the following variables in your environment:

| Variable        | Description                                        |
| --------------- | -------------------------------------------------- |
| `DB_USERNAME`   | MySQL username                                     |
| `DB_PASSWORD`   | MySQL password                                     |
| `MAIL_USERNAME` | Email account used for sending verification emails |
| `MAIL_PASSWORD` | Email account/app password                         |
| `JWT_SECRET`    | Secret key used for JWT signing                    |

Configure the application properties to reference these environment variables. Never commit actual credentials or signing secrets to source control.

### 4. Run the application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux/macOS:

```bash
./mvnw spring-boot:run
```

The application runs on:

`http://localhost:8081`

### 5. Access Swagger UI

Once the application is running, open:

`http://localhost:8081/swagger-ui/index.html`

Use Swagger UI to explore and test the available REST API endpoints.

## Automated Testing

Testing is an important part of this project.

The application includes automated tests covering authentication, JWT processing, refresh-token management, email services, verification tokens, controller behaviour and authorization rules.

**Latest full test-suite result:**

| Metric         |  Result |
| -------------- | ------: |
| Tests executed |      64 |
| Failures       |       0 |
| Errors         |       0 |
| Skipped        |       0 |
| Build result   | SUCCESS |

### Run the tests

Windows:

```powershell
.\mvnw.cmd test
```

Linux/macOS:

```bash
./mvnw test
```

The test suite uses JUnit 5, Mockito and Spring MockMvc.

## Security Considerations

- Passwords are hashed using BCrypt rather than stored as plaintext.
- Sensitive configuration is externalized through environment variables.
- Protected endpoints require authentication.
- Administrative endpoints enforce role-based authorization.
- Invalid and expired tokens are rejected.
- Refresh tokens can be revoked through logout.
- Error messages avoid unnecessarily exposing sensitive authentication details.

## Project Status

**Backend development and automated testing milestone completed.**

The current implementation provides the core authentication, authorization and administrative functionality.

Future development can extend the system with a frontend application and additional features.

## What I Learned

This project has provided practical experience with:

- Designing RESTful APIs.
- Building backend applications using Spring Boot.
- Implementing Spring Security and JWT authentication.
- Managing access and refresh tokens.
- Working with relational databases and JPA.
- Implementing role-based access control.
- Writing unit and controller tests.
- Handling application exceptions consistently.
- Managing configuration and sensitive environment variables.
- Using Git and GitHub throughout the development process.

## Author

**Hinyikiwile Maluleke**

Software Developer | BSc Information Technology

Focused on building secure backend systems, REST APIs and full-stack applications using modern software development technologies.
