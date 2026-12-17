# DevConnect API

**Group:** A

A Spring Boot REST API for managing developers, their skills, projects, and project memberships.

## 1. Technology Stack

- Java 25
- Spring Boot
- Spring Data JPA / Hibernate
- PostgreSQL
- H2 Database (integration testing)
- Maven Wrapper
- Swagger / OpenAPI
- Postman

## 2. Prerequisites

Install the following before running the application:

- JDK 25
- PostgreSQL
- Git
- Postman (for API testing)

The project includes a Maven Wrapper, so a separate Maven installation is not required.

## 3. Project Setup

### Step 1: Clone the repository

```powershell
git clone https://github.com/Manisimha14/labsubmission.git
cd labsubmission
```

If the project is inside the `DevConnect-2` directory, enter it:

```powershell
cd DevConnect-2
```

### Step 2: Create the PostgreSQL database

Open PostgreSQL or pgAdmin and create a database named:

```sql
CREATE DATABASE labsubmission;
```

### Step 3: Configure environment variables

The application loads database configuration from a `.env` file using Spring Boot's configuration import.

Create a file named `.env` in the project root, alongside `pom.xml`.

Add the following configuration:

```env
DB_URL=jdbc:postgresql://localhost:5432/labsubmission
DB_USERNAME=postgres
DB_PASSWORD=your_postgresql_password
```

Replace `your_postgresql_password` with your actual PostgreSQL password.

### Step 4: Configure Spring Boot

In `src/main/resources/application.properties`, configure the datasource as follows:

```properties
# Load environment variables from .env
spring.config.import=optional:file:.env[.properties]

# Database configuration
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}

# JPA configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# PostgreSQL dialect
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```

**Important:** Spring Boot does not automatically load `.env` files. The `spring.config.import` property enables the application to import the file as configuration.

### Step 5: Protect credentials

Add the following entries to `.gitignore`:

```gitignore
# Environment variables and secrets
.env
.env.*
!.env.example

# Build output
target/
build/

# IDE files
.idea/
.vscode/
*.iml

# Logs
*.log
logs/
```

Never commit your actual `.env` file or database credentials.

You can optionally provide a `.env.example` file containing placeholder values:

```env
DB_URL=jdbc:postgresql://localhost:5432/labsubmission
DB_USERNAME=postgres
DB_PASSWORD=replace_with_your_password
```

### Step 6: Run the application

Run these commands from the project root in PowerShell:

```powershell
.\mvnw.cmd clean test
```

Start the Spring Boot application:

```powershell
.\mvnw.cmd spring-boot:run
```

The application runs at:

```text
http://localhost:8080
```

## 4. Database Configuration

### Local development

- Database: PostgreSQL
- Database name: `labsubmission`
- Port: `5432`
- Schema management: Hibernate `ddl-auto=update`

The application creates or updates the database schema during startup.

### Integration testing

Integration tests use an isolated H2 database and do not require a running PostgreSQL instance.

This allows the test suite to execute independently of the local development database.

For production environments, use managed database migrations instead of relying on Hibernate's `update` strategy.

## 5. API Documentation

### Swagger UI

http://localhost:8080/swagger-ui.html

### OpenAPI JSON

http://localhost:8080/v3/api-docs

## 6. API Endpoints

All application APIs use the `/api/v1` base path.

### Health and Status

| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Health check |
| GET | `/api/v1/status` | Application status |

### Developer APIs

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/developers` | List all developers |
| GET | `/api/v1/developers/{id}` | Get developer by ID |
| GET | `/api/v1/developers/search?skill=Java` | Search developers by skill |
| POST | `/api/v1/developers` | Create a developer |
| PUT | `/api/v1/developers/{id}` | Replace developer fields |
| PATCH | `/api/v1/developers/{id}` | Partially update a developer |

Optional search parameters:

- `skill`: Skill name
- `name`: Developer name
- `count`: Maximum number of results

Example:

```text
GET /api/v1/developers/search?skill=Java&name=Alex&count=10
```

### Project APIs

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/projects` | List all projects |
| GET | `/api/v1/projects/{id}` | Get project by ID |
| GET | `/api/v1/projects/search?skill=Java` | Search projects by technology |
| GET | `/api/v1/projects/developers/{id}` | List projects associated with a developer |
| POST | `/api/v1/projects` | Create a project |
| PUT | `/api/v1/projects/{id}` | Replace project fields |
| PATCH | `/api/v1/projects/{id}` | Partially update a project |

## 7. Request and Response Fields

### Developer

**Create and replace request fields**

| Field | Type | Description |
|---|---|---|
| `name` | String | Developer name |
| `email` | String | Email address |
| `phoneNumber` | String | Phone number in E.164 format |
| `bio` | String | Developer biography |
| `yearsOfExperience` | Number | Years of experience |
| `githubUrl` | URL / null | GitHub profile |
| `linkedInUrl` | URL / null | LinkedIn profile |
| `skills` | Array of strings | Developer skills |

**Response fields**

- `id`
- `name`
- `email`
- `phoneNumber`
- `bio`
- `yearsOfExperience`
- `githubUrl`
- `linkedinUrl`
- `skills`
- `activeProjectCount`
- `createdAt`
- `updatedAt`

The response includes server-managed timestamps and project counts.

### Project

**Create and replace request fields**

| Field | Type | Description |
|---|---|---|
| `projectTitle` | String | Project title |
| `description` | String | Project description |
| `ownerId` | Number | Existing developer ID |
| `techStack` | Array of strings | Technologies used |
| `githubUrl` | URL / null | Project repository URL |

**Response fields**

- `id`
- `projectTitle`
- `description`
- `ownerId`
- `ownerName`
- `techStack`
- `githubUrl`
- `createdAt`
- `members`

Project members include developer IDs, roles, and join timestamps.

The project owner is automatically added as an `OWNER` member.

## 8. Update and Validation Behavior

### PATCH requests

PATCH requests update only the fields provided in the request body.

- Omitted fields remain unchanged.
- Empty arrays can be used to clear skills or technologies.
- Required fields reject `null`.
- Nullable fields can be cleared using `null`.

### PUT requests

PUT requests replace the developer or project fields according to the API's validation rules.

### Error responses

Errors use a consistent response structure containing:

- `status`
- `error`
- `message`
- `path`
- `timestamp`

Validation errors may additionally contain an `errors` field with field-level details.

## 9. Postman Testing

The project includes a Postman collection and local environment.

Import these files into Postman:

```text
postman/
├── DevConnect-Lab01.postman_collection.json
└── DevConnect-Local.postman_environment.json
```

### Testing instructions

1. Start the Spring Boot application.
2. Open Postman.
3. Import the collection and environment files.
4. Select **DevConnect Local** as the active environment.
5. Run the collection in the specified order.

The collection includes tests for:

- Health check and application status
- OpenAPI documentation
- Developer CRUD operations
- Project CRUD operations
- Developer and project search
- PATCH updates
- Project ownership and membership
- Duplicate developer behavior

The collection uses scripts to create and reuse developer and project IDs during testing.

## 10. Verification

The following checks were reported during development:

| Check | Result |
|---|---|
| Maven test execution | 5 tests passed, 0 failures |
| Integration testing | Uses isolated H2 database |
| Postman collection JSON | Syntax checked |
| Postman environment JSON | Syntax checked |
| Postman API execution | Tested successfully |

Run the following command to verify the latest code:

```powershell
.\mvnw.cmd clean test
```

## 11. Repository

GitHub repository:

https://github.com/Manisimha14/labsubmission

