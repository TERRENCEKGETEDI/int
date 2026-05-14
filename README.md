# MRMS Backend Service (int)

> **Note:** This is the backend Spring Boot service for the MRMS (Maintenance Request Management System) application. The frontend React application is located in the `frontend` folder.

## Table of Contents

- [Project Overview](#project-overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [API Endpoints](#api-endpoints)
- [Project Structure](#project-structure)
- [Database Schema](#database-schema)
- [Security](#security)
- [Contributing](#contributing)
- [License](#license)
- [Support](#support)

---

## Project Overview

The **MRMS Backend Service** (`int`) is a RESTful API built with Spring Boot that powers the Maintenance Request Management System. It provides comprehensive functionality for managing maintenance complaints, fund requests, user management, and role-based access control.

The system supports five distinct user roles:
- **Admin**: Full system access, user management
- **Finance**: Budget oversight, fund request approval
- **Supervisor**: Complaint assignment, fund request creation
- **Provider**: Assigned complaint resolution
- **Resident**: Complaint submission and tracking

---

## Features

### Core Functionality

- **User Authentication & Authorization**
  - JWT-based authentication
  - Role-based access control (RBAC)
  - Secure password handling with BCrypt

- **Complaint Management**
  - Residents can submit complaints with images
  - Track complaint status (pending, assigned, in-progress, resolved, closed)
  - Supervisor assignment of providers
  - Complaint history and audit trail

- **Fund Request Management**
  - Supervisors can create fund requests
  - Finance department approval workflow
  - Document uploads supporting requests
  - Budget tracking and statistics

- **User Management**
  - Admin can create, update, deactivate users
  - Role assignment and management
  - Profile updates

- **Category & Department Management**
  - Organize complaints by category
  - Department-based filtering

- **Messaging & Notifications**
  - Internal messaging system
  - Real-time notifications

---

## Technology Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 21 | Programming language |
| Spring Boot | 4.0.6 | Application framework |
| Spring Security | - | Authentication & authorization |
| Spring Data JPA | - | Database ORM |
| PostgreSQL | - | Primary database |
| Maven | - | Build & dependency management |
| JWT (JJWT) | 0.11.5 | Token-based authentication |
| Thymeleaf | - | Server-side templating |
| Lombok | 1.18.30 | Boilerplate code reduction |

---

## Prerequisites

Before running this application, ensure you have the following installed:

- **Java Development Kit (JDK) 21** or higher
  - [Download from Oracle](https://www.oracle.com/java/technologies/downloads/#java21) or use OpenJDK
  - Verify: `java -version`

- **Apache Maven** 3.8+ (optional - Maven wrapper included)
  - Verify: `mvn -version`
  - *Note: The project includes Maven wrapper scripts (`mvnw`/`mvnw.cmd`) so Maven installation is not strictly required.*

- **PostgreSQL** 12 or higher
  - [Download from PostgreSQL.org](https://www.postgresql.org/download/)
  - Verify: `psql --version`

- **Git** (for cloning)
  - Verify: `git --version`

---

## Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd SWP_REACT/int
```

### 2. Set Up PostgreSQL Database

Create a database named `mrms`:

```bash
# Using psql
psql -U postgres
CREATE DATABASE mrms;
\q
```

Or using createdb:
```bash
createdb -U postgres mrms
```

### 3. Configure Database Connection

Edit [`src/main/resources/application.properties`](src/main/resources/application.properties:1) to match your PostgreSQL setup:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/mrms
spring.datasource.username=your_username
spring.datasource.password=your_password
```

**Default credentials (development only):**
- Username: `postgres`
- Password: `123`

⚠️ **Security Note:** Change these credentials in production and use environment variables or external configuration.

### 4. Build the Application

Using Maven wrapper (recommended):

```bash
# On Linux/macOS
./mvnw clean install

# On Windows
mvnw.cmd clean install
```

Or using system Maven:
```bash
mvn clean install
```

This will:
- Download all dependencies
- Compile the source code
- Run tests (if any)
- Package the application as a JAR file

---

## Configuration

### Application Properties

Key configuration options in [`application.properties`](src/main/resources/application.properties:1):

| Property | Default | Description |
|----------|---------|-------------|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/mrms` | Database connection URL |
| `spring.datasource.username` | `postgres` | Database username |
| `spring.datasource.password` | `123` | Database password |
| `spring.jpa.hibernate.ddl-auto` | `update` | Auto-update schema (use `validate` or `none` in production) |
| `spring.jpa.show-sql` | `true` | Log SQL queries (set `false` in production) |

### Environment-Specific Configuration

For production deployments, consider:
- Using environment variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`
- External `application-prod.properties` file
- Docker environment variables

---

## Running the Application

### Development Mode

```bash
# Using Maven wrapper
./mvnw spring-boot:run

# Or using the compiled JAR
java -jar target/int-0.0.1-SNAPSHOT.jar
```

The application will start on **http://localhost:8080** (default Spring Boot port).

### Verify Installation

1. Open browser or API client
2. Access health endpoint: `http://localhost:8080/actuator/health` (if actuator enabled)
3. Test authentication: `POST http://localhost:8080/auth/login`

### Stopping the Application

Press `Ctrl+C` in the terminal where the application is running.

---

## API Endpoints

### Base URL
```
http://localhost:8080
```

### Authentication (`/auth`)

| Method | Endpoint | Description | Access |
|--------|----------|-------------|--------|
| POST | `/auth/register` | Register new user | Public |
| POST | `/auth/login` | User login | Public |
| GET | `/auth/logout` | User logout | Authenticated |
| GET | `/auth/me` | Get current user info | Authenticated |

### Complaints (`/complaints`)

| Method | Endpoint | Description | Access |
|--------|----------|-------------|--------|
| GET | `/complaints` | List all complaints (filtered by role) | Authenticated |
| POST | `/complaints` | Create new complaint | Resident, Admin |
| PUT | `/complaints/{id}/status` | Update complaint status | Authenticated |
| PUT | `/complaints/{id}/assign` | Assign provider to complaint | Supervisor |
| DELETE | `/complaints/{id}` | Soft delete complaint | Authenticated |

### Fund Requests (`/fund-requests`)

| Method | Endpoint | Description | Access |
|--------|----------|-------------|--------|
| GET | `/fund-requests` | List fund requests (role-filtered) | Authenticated |
| POST | `/fund-requests` | Create fund request | Supervisor |
| PUT | `/fund-requests/{id}` | Update fund request | Supervisor |
| PUT | `/fund-requests/{id}/submit` | Submit for approval | Supervisor |
| PUT | `/fund-requests/{id}/approve` | Approve fund request | Finance |
| POST | `/fund-requests/{id}/documents` | Upload supporting document | Authenticated |
| GET | `/fund-requests/stats/summary` | Get statistics | Admin, Finance, Supervisor |

### Users (`/users`)

| Method | Endpoint | Description | Access |
|--------|----------|-------------|--------|
| GET | `/users` | List all users (optional role filter) | Admin, Supervisor |
| GET | `/users/{id}` | Get user by ID | Admin |
| POST | `/users` | Create new user | Admin |
| PUT | `/users/profile` | Update own profile | Authenticated |
| PUT | `/users/{id}` | Update user | Admin |
| DELETE | `/users/{id}` | Delete user | Admin |
| PUT | `/users/{id}/role` | Change user role | Admin |
| PUT | `/users/{id}/deactivate` | Deactivate user | Admin |
| PUT | `/users/{id}/activate` | Activate user | Admin |

### Additional Endpoints

- **Categories**: `GET /categories`, `POST /categories` (Admin)
- **Departments**: `GET /departments`, `POST /departments` (Admin)
- **Budgets**: `GET /budget`, `PUT /budget` (Finance, Admin)
- **Messages**: `GET /messages`, `POST /messages` (Authenticated)
- **Notifications**: `GET /notifications` (Authenticated)
- **Payments**: `GET /payments`, `POST /payments` (Finance)

---

## Project Structure

```
int/
├── src/main/java/com/mrms/bl/
│   ├── IntApplication.java              # Main Spring Boot application
│   ├── config/
│   │   └── SecurityConfig.java          # Security configuration
│   ├── controller/
│   │   ├── AuthController.java          # Authentication endpoints
│   │   ├── ComplaintController.java     # Complaint management
│   │   ├── FundRequestController.java   # Fund request handling
│   │   ├── UserController.java          # User management
│   │   ├── CategoryController.java      # Category CRUD
│   │   ├── DepartmentController.java    # Department CRUD
│   │   ├── BudgetController.java        # Budget management
│   │   ├── MessageController.java       # Messaging system
│   │   ├── NotificationController.java  # Notifications
│   │   ├── PaymentController.java       # Payment processing
│   │   └── GlobalControllerAdvice.java  # Exception handling
│   ├── dto/                             # Data Transfer Objects
│   │   ├── AuthDto.java
│   │   └── UserDto.java
│   ├── entity/                          # JPA Entities
│   │   ├── User.java
│   │   ├── Complaint.java
│   │   ├── FundRequest.java
│   │   ├── Category.java
│   │   ├── Department.java
│   │   ├── Budget.java
│   │   ├── Message.java
│   │   ├── Notification.java
│   │   ├── Payment.java
│   │   └── [Audit/History entities]
│   ├── repository/                      # Spring Data JPA Repositories
│   │   ├── UserRepository.java
│   │   ├── ComplaintRepository.java
│   │   ├── FundRequestRepository.java
│   │   └── [...]
│   ├── service/                         # Business Logic Layer
│   │   ├── AuthService.java
│   │   ├── ComplaintService.java
│   │   ├── FundRequestService.java
│   │   ├── UserService.java
│   │   └── [...]
│   └── security/
│       ├── JwtAuthenticationFilter.java
│       ├── JwtUtil.java
│       └── TokenRefreshFilter.java
├── src/main/resources/
│   ├── application.properties           # Application configuration
│   ├── templates/                       # Thymeleaf HTML templates
│   │   ├── index.html
│   │   ├── login.html
│   │   ├── register.html
│   │   ├── profile.html
│   │   ├── fragments/
│   │   │   ├── layout.html
│   │   │   ├── navbar.html
│   │   │   ├── sidebar.html
│   │   │   └── footer.html
│   │   └── pages/
│   │       ├── admin/
│   │       ├── finance/
│   │       ├── supervisor/
│   │       ├── provider/
│   │       └── resident/
│   └── static/                          # Static assets (CSS, JS, images)
├── pom.xml                              # Maven configuration
└── mvnw / mvnw.cmd                      # Maven wrapper scripts
```

---

## Database Schema

The application uses PostgreSQL with JPA/Hibernate. Key tables:

- **users** - User accounts and profiles
- **complaints** - Maintenance complaints
- **complaint_history** - Status change tracking
- **complaint_images** - Attached images
- **fund_requests** - Financial requests
- **fund_request_documents** - Supporting documents
- **fund_request_history** - Approval workflow tracking
- **fund_request_audit** - Audit logs
- **categories** - Complaint categories
- **departments** - Organizational departments
- **budget** - Budget allocations
- **messages** - Internal messaging
- **notifications** - User notifications
- **payments** - Payment records

Schema definition available at: [`../schema.sql`](../schema.sql:1)

---

## Security

### Authentication Flow

1. User submits credentials to `/auth/login`
2. System validates against database
3. JWT token generated and set as HTTP-only cookie
4. Token included in subsequent requests
5. `JwtAuthenticationFilter` validates token on each request
6. User authorities loaded from database

### Authorization

- Role-based access using `@PreAuthorize` annotations
- Method-level security enabled
- Endpoint-level restrictions (e.g., only supervisors can assign providers)

### JWT Token

- **Algorithm**: HMAC SHA
- **Expiration**: 24 hours (configurable in `JwtUtil`)
- **Storage**: HTTP-only cookie (secure in production)

---

## Contributing

We welcome contributions! Please follow these guidelines:

### Reporting Issues

1. Check existing [issues](../../issues) to avoid duplicates
2. Create a new issue with:
   - Clear title and description
   - Steps to reproduce (for bugs)
   - Expected vs actual behavior
   - Screenshots if applicable
   - Environment details

### Submitting Pull Requests

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature`
3. Follow code style conventions (use Lombok, consistent naming)
4. Add tests for new functionality
5. Ensure all tests pass: `./mvnw test`
6. Commit with clear messages
7. Push and create a Pull Request

### Code Style

- Follow Spring Boot conventions
- Use meaningful variable/method names
- Add Javadoc comments for public APIs
- Keep controllers thin; business logic in services
- Use DTOs for request/response objects

---

## License

This project is licensed under the **MIT License** - see the [LICENSE](../LICENSE) file for details.

---

## Support

For questions or support:
- Create an issue in the repository
- Contact the development team
- Refer to [LOCAL_DEVELOPMENT.md](../LOCAL_DEVELOPMENT.md) for setup help

---

## Related Documentation

- [Frontend README](../frontend/README.md)
- [Local Development Guide](../LOCAL_DEVELOPMENT.md)
- [Implementation Summary](../IMPLEMENTATION_SUMMARY.md)
- [Audit Report](../AUDIT_REPORT.md)

---

**Last Updated:** 2025-05-14  
**Version:** 0.0.1-SNAPSHOT  
**Maintained by:** MRMS Development Team
